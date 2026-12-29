package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

public record ResetPasswordRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "must be the 6-digit code") String code,
        @NotBlank @Size(min = 8, max = 64) String newPassword) {
}
