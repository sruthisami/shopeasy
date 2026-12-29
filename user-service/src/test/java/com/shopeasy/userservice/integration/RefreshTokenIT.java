package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/** Refresh tokens: swap for a new access token; each one works only once (rotation); logout revokes it. */
class RefreshTokenIT extends IntegrationTestBase {

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    @Test
    void refresh_givesNewTokens_andOldRefreshTokenIsUsedUp() throws Exception {
        TestUser u = newUser();

        String json = refresh(u.refreshToken()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String newAccess = JsonPath.read(json, "$.accessToken");
        String newRefresh = JsonPath.read(json, "$.refreshToken");
        assertThat(newRefresh).isNotEqualTo(u.refreshToken());

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bearer(newAccess)))
               .andExpect(status().isOk());                                  // new access token works

        refresh(u.refreshToken()).andExpect(status().isUnauthorized());       // old one: already used
    }

    @Test
    void logoutWithRefreshToken_revokesIt() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(post("/api/v1/auth/logout"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + u.refreshToken() + "\"}"))
               .andExpect(status().isNoContent());

        refresh(u.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void madeUpRefreshToken_returns401() throws Exception {
        refresh("not-a-real-token").andExpect(status().isUnauthorized());
    }
}
