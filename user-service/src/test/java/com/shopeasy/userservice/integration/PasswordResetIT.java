package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;

import com.shopeasy.userservice.service.OneTimeCodeService;
import com.shopeasy.userservice.service.PasswordResetService;

/** Forgot password -> 6-digit code -> new password. The old password and old tokens stop working. */
class PasswordResetIT extends IntegrationTestBase {

    private static final String SAME_ANSWER = "If this email is registered, a reset code has been sent";

    @Autowired
    private StringRedisTemplate redis;

    private void forgot(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + email + "\"}"))
               .andExpect(status().isAccepted())
               .andExpect(jsonPath("$.message").value(SAME_ANSWER));
    }

    private org.springframework.test.web.servlet.ResultActions reset(String email, String code, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","code":"%s","newPassword":"%s"}
                        """.formatted(email, code, newPassword)));
    }

    @Test
    void unknownEmail_getsTheSameAnswer() throws Exception {
        forgot("nobody-" + uniqueEmail());                                    // 202, same message: no hint
    }

    @Test
    void rightCode_setsNewPassword_andLogsOutOldTokens() throws Exception {
        TestUser u = newUser();
        forgot(u.email());
        String code = redis.opsForValue().get(OneTimeCodeService.key(PasswordResetService.PURPOSE, u.email()));
        assertThat(code).hasSize(6);

        reset(u.email(), code, "NewPass@456").andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + u.email() + "\",\"password\":\"" + PASSWORD + "\"}"))
               .andExpect(status().isUnauthorized());                         // old password no longer works
        loginAndGetToken(u.email(), "NewPass@456");                           // new one does (200)

        mockMvc.perform(auth(get("/api/v1/users/me"), u))
               .andExpect(status().isUnauthorized());                         // token from before the reset: revoked

        reset(u.email(), code, "Other@789").andExpect(status().isBadRequest()); // a code works only once
    }

    @Test
    void wrongCode_returns400() throws Exception {
        TestUser u = newUser();
        forgot(u.email());
        String code = redis.opsForValue().get(OneTimeCodeService.key(PasswordResetService.PURPOSE, u.email()));
        String wrong = "000000".equals(code) ? "111111" : "000000";

        reset(u.email(), wrong, "NewPass@456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid or expired code"));
    }
}
