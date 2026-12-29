package com.shopeasy.userservice.dto;

// Optional body for logout: the refresh token of this device, so it stops working too
public record LogoutRequest(String refreshToken) {
}
