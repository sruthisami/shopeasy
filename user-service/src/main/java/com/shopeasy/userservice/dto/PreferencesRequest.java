package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

import java.util.List;

public record PreferencesRequest(
        @NotBlank @Pattern(regexp = "^(en|hi|te|ta|kn)$", message = "must be en, hi, te, ta or kn") String language,
        @NotBlank @Pattern(regexp = "^(INR|USD)$", message = "must be INR or USD") String currency,
        @Size(max = 8) List<@Pattern(regexp = "^(MEN_FASHION|WOMEN_FASHION|KIDS|BEAUTY|ELECTRONICS|HOME|SPORTS|BOOKS)$",
                message = "unknown category") String> favouriteCategories,
        boolean orderUpdates,
        boolean marketingEmails,
        boolean smsNotifications,
        boolean whatsappNotifications) {
}
