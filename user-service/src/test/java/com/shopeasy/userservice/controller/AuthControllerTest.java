package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.config.JwtConfig;
import com.shopeasy.userservice.config.SecurityConfig;
import com.shopeasy.userservice.dto.RegisterRequest;
import com.shopeasy.userservice.dto.UserResponse;
import com.shopeasy.userservice.exception.DuplicateResourceException;
import com.shopeasy.userservice.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;   // Spring Boot 4 location
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)   // starts ONLY the web layer: no DB, no service
@Import({SecurityConfig.class, JwtConfig.class})   // our real security rules
class AuthControllerTest {

    @Autowired MockMvc mockMvc;         // fake HTTP client
    @MockitoBean UserService userService;   // fake services inside Spring
    @MockitoBean AuthService authService;
    @MockitoBean TokenBlacklistService tokenBlacklistService;
    @MockitoBean RefreshTokenService refreshTokenService;
    @MockitoBean PasswordResetService passwordResetService;

    private static final String VALID_JSON = """
            {"email":"veera@test.com","password":"Secret@123",
             "firstName":"Veera","lastName":"Ch","phone":"9876543210","acceptedTerms":true}
            """;

    @Test
    void register_valid_returns201() throws Exception {
        when(userService.register(any(RegisterRequest.class))).thenReturn(
                new UserResponse(1L, "veera@test.com", "Veera", "Ch", "9876543210",
                        "ACTIVE", Set.of("ROLE_USER"), false, false, null));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/users/1"))
                .andExpect(jsonPath("$.email").value("veera@test.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());   // never leaked
    }

    @Test
    void register_invalidEmail_returns400WithFieldError() throws Exception {
        String bad = """
                {"email":"not-an-email","password":"Secret@123","firstName":"Veera","lastName":"Ch",
                 "phone":"9876543210","acceptedTerms":true}
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void register_withoutTerms_returns400() throws Exception {
        String noTerms = VALID_JSON.replace("\"acceptedTerms\":true", "\"acceptedTerms\":false");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(noTerms))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.acceptedTerms").exists());
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        when(userService.register(any(RegisterRequest.class)))
                .thenThrow(new DuplicateResourceException("Email already registered: veera@test.com"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void forgotPassword_isPublic_andAlwaysReturns202() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")              // no token
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"anyone@test.com\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").exists());
        verify(passwordResetService).requestReset(anyString());
    }

    @Test
    void malformedJson_returns400_not500() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }
}
