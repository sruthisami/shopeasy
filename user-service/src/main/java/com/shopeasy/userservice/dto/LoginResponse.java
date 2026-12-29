package com.shopeasy.userservice.dto;

// accessToken: short-lived JWT (15 min). refreshToken: long-lived (7 days), used only to get a new access token.
public record LoginResponse(String accessToken, String refreshToken, String tokenType,
                            long expiresInSeconds, UserResponse user) {
}
