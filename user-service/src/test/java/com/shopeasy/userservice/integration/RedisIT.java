package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import com.jayway.jsonpath.JsonPath;

/**
 * The three Redis jobs, checked against the REAL Redis in Docker:
 * profile cache, logout blacklist and login lockout.
 */
class RedisIT extends IntegrationTestBase {

    @Autowired
    private StringRedisTemplate redis;   // like redis-cli, but from Java

    @Test
    void getMe_putsProfileInCache() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        String token = loginAndGetToken(email, PASSWORD);

        String body = mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
               .andExpect(status().isOk())
               .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");

        assertThat(redis.hasKey("user-profile::" + id)).isTrue();             // @Cacheable stored it
    }

    @Test
    void logout_blacklistsToken() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        String token = loginAndGetToken(email, PASSWORD);

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
               .andExpect(status().isNoContent());                      // 204

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
               .andExpect(status().isUnauthorized());                   // same token now refused

        assertThat(redis.hasKey("jwt:blacklist:" + jtiOf(token))).isTrue();
    }

    @Test
    void fiveWrongPasswords_locksAccount() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"%s","password":"Wrong@123"}
                                    """.formatted(email)))
                   .andExpect(status().isUnauthorized());               // 401 five times
        }

        assertThat(redis.opsForValue().get("login:attempts:" + email)).isEqualTo("5");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, PASSWORD)))
               .andExpect(status().isForbidden());                      // even the RIGHT password: 403 locked
    }

    /** Reads the token ID (jti) from the JWT's middle part (payload), which is Base64 JSON. */
    private String jtiOf(String token) {
        String payloadJson = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]), StandardCharsets.UTF_8);
        return JsonPath.read(payloadJson, "$.jti");
    }
}
