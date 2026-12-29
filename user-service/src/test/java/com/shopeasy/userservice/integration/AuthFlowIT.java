package com.shopeasy.userservice.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import com.shopeasy.userservice.entity.User;

/**
 * Registration and login against the REAL database (MySQL in Docker).
 * After each API call we read MySQL directly to prove what was saved.
 */
class AuthFlowIT extends IntegrationTestBase {

    @Test
    void register_savesUserWithHashedPasswordRoleAndConsent() throws Exception {
        String email = uniqueEmail();

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, PASSWORD)))
               .andExpect(status().isCreated())                         // 201
               .andExpect(jsonPath("$.email").value(email))
               .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))   // default role
               .andExpect(jsonPath("$.emailVerified").value(false))    // must confirm the code first
               .andExpect(jsonPath("$.passwordHash").doesNotExist());  // never leaked

        User saved = userRepository.findByEmail(email).orElseThrow();  // REAL row in MySQL
        assertThat(saved.getPasswordHash()).startsWith("$2a$");        // BCrypt hash
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);    // not the plain password
        assertThat(saved.getTermsAcceptedAt()).isNotNull();            // privacy: consent recorded
        assertThat(saved.getPrivacyPolicyVersion()).isNotBlank();
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);                                      // first time: 201

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(email, PASSWORD)))
               .andExpect(status().isConflict());                       // second time: 409
    }

    @Test
    void register_invalidBody_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"123","firstName":"V1","lastName":"",
                                 "phone":"12345","acceptedTerms":true}
                                """))
               .andExpect(status().isBadRequest())                      // 400
               .andExpect(jsonPath("$.fieldErrors.email").exists())
               .andExpect(jsonPath("$.fieldErrors.password").exists())
               .andExpect(jsonPath("$.fieldErrors.firstName").exists()) // digits not allowed in a name
               .andExpect(jsonPath("$.fieldErrors.lastName").exists())  // last name is required
               .andExpect(jsonPath("$.fieldErrors.phone").exists());    // must be a 10-digit mobile

        assertThat(userRepository.findByEmail("not-an-email")).isEmpty();   // nothing saved
    }

    @Test
    void register_withoutAcceptingTerms_returns400() throws Exception {
        String email = uniqueEmail();
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","firstName":"Test","lastName":"User",
                                 "phone":"%s","acceptedTerms":false}
                                """.formatted(email, PASSWORD, uniquePhone())))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.fieldErrors.acceptedTerms").exists());

        assertThat(userRepository.findByEmail(email)).isEmpty();
    }

    @Test
    void login_correctPassword_returnsAccessAndRefreshToken() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        String token = loginAndGetToken(email, PASSWORD);              // helper checks 200

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3);                     // a JWT has 3 parts: header.payload.signature
        assertThat(newUser().refreshToken()).isNotBlank();
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        register(email, PASSWORD);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Wrong@123"}
                                """.formatted(email)))
               .andExpect(status().isUnauthorized());                   // 401
    }
}
