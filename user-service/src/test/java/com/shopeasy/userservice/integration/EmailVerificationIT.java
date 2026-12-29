package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;

import com.shopeasy.userservice.service.EmailVerificationService;
import com.shopeasy.userservice.service.OneTimeCodeService;

/**
 * Email verification: registering sends a 6-digit code (we read it from Redis, where the app keeps it,
 * instead of from an email inbox), and confirming it sets emailVerified=true.
 */
class EmailVerificationIT extends IntegrationTestBase {

    @Autowired
    private StringRedisTemplate redis;

    private String codeFor(Long userId) {
        return redis.opsForValue().get(OneTimeCodeService.key(EmailVerificationService.PURPOSE, String.valueOf(userId)));
    }

    @Test
    void rightCode_verifiesEmail() throws Exception {
        TestUser u = newUser();
        String code = codeFor(u.id());

        mockMvc.perform(auth(post("/api/v1/users/me/email-verification/confirm"), u)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code + "\"}"))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.emailVerified").value(true));

        mockMvc.perform(auth(get("/api/v1/users/me"), u))
               .andExpect(jsonPath("$.emailVerified").value(true));            // cache was cleared too
    }

    @Test
    void wrongCode_returns400() throws Exception {
        TestUser u = newUser();
        String wrong = "000000".equals(codeFor(u.id())) ? "111111" : "000000";

        mockMvc.perform(auth(post("/api/v1/users/me/email-verification/confirm"), u)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + wrong + "\"}"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.message").value("Invalid or expired code"));
    }

    @Test
    void askingForANewCodeTooSoon_returns429() throws Exception {
        TestUser u = newUser();                                                   // registration just sent one
        mockMvc.perform(auth(post("/api/v1/users/me/email-verification"), u))
               .andExpect(status().isTooManyRequests());
    }
}
