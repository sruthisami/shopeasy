package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyEmailRequest(@NotBlank @Pattern(regexp = "^\\d{6}$", message = "must be the 6-digit code") String code) {
}
