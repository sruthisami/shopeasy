package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;

/** Privacy: download my data; deleting the account removes personal data and frees the email. */
class PrivacyIT extends IntegrationTestBase {

    @Test
    void export_containsMyData() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(post("/api/v1/users/me/addresses"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\":\"Home\",\"line1\":\"Flat 1\"}"))
               .andExpect(status().isCreated());

        mockMvc.perform(auth(get("/api/v1/users/me/export"), u))
               .andExpect(status().isOk())
               .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
               .andExpect(jsonPath("$.account.email").value(u.email()))
               .andExpect(jsonPath("$.termsAcceptedAt").exists())
               .andExpect(jsonPath("$.addresses.length()").value(1))
               .andExpect(jsonPath("$.preferences.marketingEmails").value(false));
    }

    @Test
    void deleteAccount_anonymisesData_andEmailCanBeUsedAgain() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(delete("/api/v1/users/me"), u)).andExpect(status().isNoContent());

        User row = userRepository.findById(u.id()).orElseThrow();
        assertThat(row.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(row.getEmail()).startsWith("deleted-");          // real email removed
        assertThat(row.getPhone()).isNull();

        mockMvc.perform(auth(get("/api/v1/users/me"), u)).andExpect(status().isUnauthorized());   // logged out
        register(u.email(), PASSWORD);                                                           // 201 again
    }
}
