package com.shopeasy.userservice.dto;

import java.time.LocalDateTime;
import java.util.List;

/** The saved profile. When nothing is saved yet, gender is null and every list is empty. */
public record StyleProfileResponse(
        String gender, Integer heightCm, String topSize, String dressSize, Integer bottomWaist,
        Integer shoeSizeUk, Integer chestCm, Integer bustCm, Integer waistCm, Integer hipCm,
        String fitPreference, String hairType, String hairLength, List<String> hairConcerns,
        String beardStyle, List<String> beardConcerns, String skinType, String skinTone,
        List<String> skinConcerns, LocalDateTime updatedAt) {
}
