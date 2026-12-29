package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

// Input for "create user". The annotations are checked by @Valid in the controller.
// Same rules as the React form, because the frontend can be bypassed (e.g. with curl).
public record RegisterRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(min = 2, max = 50) @Pattern(regexp = FieldRules.NAME, message = FieldRules.NAME_MESSAGE) String firstName,
        @NotBlank @Size(min = 1, max = 50) @Pattern(regexp = FieldRules.NAME, message = FieldRules.NAME_MESSAGE) String lastName,
        @NotBlank @Pattern(regexp = FieldRules.PHONE, message = FieldRules.PHONE_MESSAGE) String phone,
        @NotNull(message = "you must accept the Terms and Privacy Policy")
        @AssertTrue(message = "you must accept the Terms and Privacy Policy") Boolean acceptedTerms) {
}
