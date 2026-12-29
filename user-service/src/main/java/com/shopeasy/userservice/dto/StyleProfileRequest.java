package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Size & beauty profile. Every field except gender is optional.
 * Which values are allowed depends on the gender: StyleProfileService checks them against StyleOptions.
 */
public record StyleProfileRequest(
        @NotBlank @Pattern(regexp = "^(MALE|FEMALE|OTHER|PREFER_NOT_TO_SAY)$",
                message = "must be MALE, FEMALE, OTHER or PREFER_NOT_TO_SAY") String gender,
        @Min(100) @Max(250) Integer heightCm,
        String topSize,
        String dressSize,
        Integer bottomWaist,
        Integer shoeSizeUk,
        @Min(60) @Max(160) Integer chestCm,
        @Min(60) @Max(160) Integer bustCm,
        @Min(50) @Max(160) Integer waistCm,
        @Min(60) @Max(170) Integer hipCm,
        String fitPreference,
        String hairType,
        String hairLength,
        @Size(max = 10) List<String> hairConcerns,
        String beardStyle,
        @Size(max = 10) List<String> beardConcerns,
        String skinType,
        String skinTone,
        @Size(max = 10) List<String> skinConcerns) {
}
