package com.shopeasy.userservice.dto;

import java.time.LocalDateTime;
import java.util.Set;

// Output sent back to the client. It has no passwordHash, on purpose. Serializable so Redis can cache it.
public record UserResponse(
        Long id, String email, String firstName, String lastName,
        String phone, String status, Set<String> roles, boolean emailVerified, boolean hasPhoto,
        LocalDateTime createdAt) implements java.io.Serializable {
}
