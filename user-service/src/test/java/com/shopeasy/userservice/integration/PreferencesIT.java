package com.shopeasy.userservice.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Preferences: privacy-friendly defaults (marketing OFF), save, and validation. */
class PreferencesIT extends IntegrationTestBase {

    @Test
    void newUser_getsPrivacyFriendlyDefaults() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(get("/api/v1/users/me/preferences"), u))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.language").value("en"))
               .andExpect(jsonPath("$.currency").value("INR"))
               .andExpect(jsonPath("$.orderUpdates").value(true))
               .andExpect(jsonPath("$.marketingEmails").value(false))      // opt-in, never on by default
               .andExpect(jsonPath("$.whatsappNotifications").value(false));
    }

    @Test
    void save_thenReadBack() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/preferences"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language":"te","currency":"INR","favouriteCategories":["BEAUTY","ELECTRONICS"],
                                 "orderUpdates":true,"marketingEmails":true,"smsNotifications":false,
                                 "whatsappNotifications":true}
                                """))
               .andExpect(status().isOk());

        mockMvc.perform(auth(get("/api/v1/users/me/preferences"), u))
               .andExpect(jsonPath("$.language").value("te"))
               .andExpect(jsonPath("$.favouriteCategories.length()").value(2))
               .andExpect(jsonPath("$.marketingEmails").value(true));
    }

    @Test
    void invalidLanguageOrCategory_returns400() throws Exception {
        TestUser u = newUser();
        mockMvc.perform(auth(put("/api/v1/users/me/preferences"), u)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language":"fr","currency":"EUR","favouriteCategories":["CARS"],
								 "orderUpdates":true,"marketingEmails":false,"smsNotifications":false,
								 "whatsappNotifications":false}
                                """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.language").exists())
               .andExpect(jsonPath("$.fieldErrors.currency").exists());
    }
}
