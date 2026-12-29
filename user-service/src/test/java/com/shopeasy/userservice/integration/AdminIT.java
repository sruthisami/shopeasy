package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Admin user management: only ROLE_ADMIN; search; block stops the user at once; unblock lets them back. */
class AdminIT extends IntegrationTestBase {

    @Test
    void normalUser_cannotUseAdminApi() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(get("/api/v1/admin/users"), u)).andExpect(status().isForbidden());
    }

    @Test
    void admin_canSearchUsers() throws Exception {
        TestUser admin = newAdmin();
        TestUser u = newUser();

        mockMvc.perform(auth(get("/api/v1/admin/users").param("q", u.email()), admin))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.totalElements").value(1))
               .andExpect(jsonPath("$.content[0].email").value(u.email()))
               .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    @Test
    void block_stopsLoginAndCurrentTokens_unblock_letsUserBack() throws Exception {
        TestUser admin = newAdmin();
        TestUser u = newUser();

        mockMvc.perform(auth(patch("/api/v1/admin/users/" + u.id() + "/block"), admin))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.status").value("BLOCKED"));

        mockMvc.perform(auth(get("/api/v1/users/me"), u)).andExpect(status().isUnauthorized());   // token revoked
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + u.email() + "\",\"password\":\"" + PASSWORD + "\"}"))
               .andExpect(status().isForbidden());                                                // can't log in

        mockMvc.perform(auth(patch("/api/v1/admin/users/" + u.id() + "/unblock"), admin))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.status").value("ACTIVE"));
        loginAndGetToken(u.email(), PASSWORD);                                                    // 200 again
    }

    @Test
    void admin_cannotBlockThemselves() throws Exception {
        TestUser admin = newAdmin();
        mockMvc.perform(auth(patch("/api/v1/admin/users/" + admin.id() + "/block"), admin))
               .andExpect(status().isBadRequest());
    }
}
