package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

/**
 * Authentication ("who are you?" -> 401) and authorization ("what may you do?" -> 403)
 * with the REAL Spring Security setup and real JWTs.
 */
class SecurityIT extends IntegrationTestBase {

    @Test
    void me_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))                        // no Authorization header
               .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withFakeToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer("abc.def.ghi")))   // signature can't match
               .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withValidToken_returnsOwnProfile() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        String token = loginAndGetToken(email, PASSWORD);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.email").value(email));            // the user ID came from the token
    }

    @Test
    void admin_withUserToken_returns403() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);
        String token = loginAndGetToken(email, PASSWORD);               // a normal ROLE_USER

        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
               .andExpect(status().isForbidden());                      // 403: logged in, but wrong role
    }
}
