package com.shopeasy.userservice.dto;

import java.time.LocalDateTime;
import java.util.Set;

/** What an admin sees about a user in the user-management screen. */
public record AdminUserResponse(Long id, String email, String firstName, String lastName, String phone,
                                String status, Set<String> roles, boolean emailVerified,
                                LocalDateTime createdAt, LocalDateTime lastLoginAt) {
}
