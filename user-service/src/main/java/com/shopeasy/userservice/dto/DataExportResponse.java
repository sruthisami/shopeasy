package com.shopeasy.userservice.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Privacy: everything user-service stores about the user, in one downloadable JSON file. */
public record DataExportResponse(
        LocalDateTime exportedAt,
        UserResponse account,
        LocalDateTime termsAcceptedAt,
        String privacyPolicyVersion,
        LocalDateTime lastLoginAt,
        List<AddressResponse> addresses,
        StyleProfileResponse styleProfile,
        PreferencesResponse preferences,
        boolean hasProfilePhoto) {
}
