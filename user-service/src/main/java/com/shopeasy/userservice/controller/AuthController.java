package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.dto.*;
import com.shopeasy.userservice.service.AuthService;
import com.shopeasy.userservice.service.PasswordResetService;
import com.shopeasy.userservice.service.RefreshTokenService;
import com.shopeasy.userservice.service.TokenBlacklistService;
import com.shopeasy.userservice.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController                       // returns JSON, not HTML pages
@RequestMapping("/api/v1/auth")       // base URL; v1 = API version
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthService authService;
    private final TokenBlacklistService tokenBlacklistService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetService passwordResetService;

    // POST /api/v1/auth/register -> 201 Created + Location header (public)
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse created = userService.register(request);
        return ResponseEntity.created(URI.create("/api/v1/users/" + created.id())).body(created);
    }

    // POST /api/v1/auth/login -> 200 with access token + refresh token (public)
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, clientIp(http));
    }

    // POST /api/v1/auth/refresh -> 200 with NEW access + refresh tokens; the old refresh token is used up (public)
    @PostMapping("/refresh")
    public LoginResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    // POST /api/v1/auth/logout -> 204; this access token and (if sent) this refresh token stop working
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt,
                                       @RequestBody(required = false) LogoutRequest request) {
        tokenBlacklistService.blacklist(jwt.getId(), jwt.getExpiresAt());
        if (request != null) refreshTokenService.revoke(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    // POST /api/v1/auth/forgot-password -> 202, ALWAYS the same answer (doesn't reveal registered emails)
    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(new MessageResponse("If this email is registered, a reset code has been sent"));
    }

    // POST /api/v1/auth/reset-password -> 204 when the code is right; 400 otherwise
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.reset(request);
        return ResponseEntity.noContent().build();
    }

    // Behind the API Gateway the real client IP arrives in X-Forwarded-For
    private String clientIp(HttpServletRequest http) {
        String forwarded = http.getHeader("X-Forwarded-For");
        return (forwarded != null && !forwarded.isBlank()) ? forwarded.split(",")[0].trim() : http.getRemoteAddr();
    }
}
