package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

// Input for "edit my details". Email and password are changed through separate flows.
public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 50) @Pattern(regexp = FieldRules.NAME, message = FieldRules.NAME_MESSAGE) String firstName,
        @NotBlank @Size(min = 1, max = 50) @Pattern(regexp = FieldRules.NAME, message = FieldRules.NAME_MESSAGE) String lastName,
        @NotBlank @Pattern(regexp = FieldRules.PHONE, message = FieldRules.PHONE_MESSAGE) String phone) {
}
