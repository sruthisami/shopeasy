package com.shopeasy.userservice.style;

import java.util.List;
import java.util.Map;

/**
 * The size & beauty choices for each gender. This is the ONE source of truth:
 * StyleProfileService checks saved values against it, and the React page reads it
 * from GET /api/v1/style-options to build its dropdowns and tick boxes.
 */
public final class StyleOptions {

    private StyleOptions() { }

    public record Range(int min, int max) { }

    public record GenderOptions(
            List<String> topSizes, List<String> dressSizes, Range bottomWaist, Range shoeSizeUk,
            List<String> measurements,          // which body measurements apply: chestCm, bustCm, waistCm, hipCm
            List<String> fitPreferences,
            List<String> hairTypes, List<String> hairLengths, List<String> hairConcerns,
            List<String> beardStyles, List<String> beardConcerns,
            List<String> skinTypes, List<String> skinTones, List<String> skinConcerns) { }

    private static final List<String> SIZES_XS_XXL = List.of("XS", "S", "M", "L", "XL", "XXL");
    private static final List<String> HAIR_TYPES = List.of("STRAIGHT", "WAVY", "CURLY", "COILY");
    private static final List<String> HAIR_LENGTHS = List.of("SHORT", "MEDIUM", "LONG");
    private static final List<String> SKIN_TYPES = List.of("NORMAL", "OILY", "DRY", "COMBINATION", "SENSITIVE");
    private static final List<String> SKIN_TONES = List.of("FAIR", "LIGHT", "MEDIUM", "TAN", "DEEP");
    private static final List<String> SKIN_CONCERNS =
            List.of("ACNE", "PIGMENTATION", "DARK_CIRCLES", "DULLNESS", "FINE_LINES", "SENSITIVITY");

    private static final GenderOptions MALE = new GenderOptions(
            List.of("S", "M", "L", "XL", "XXL"), List.of(), new Range(28, 44), new Range(5, 13),
            List.of("chestCm", "waistCm"),
            List.of("SLIM", "REGULAR", "RELAXED"),
            HAIR_TYPES, HAIR_LENGTHS,
            List.of("HAIR_FALL", "THINNING", "DANDRUFF", "PREMATURE_GREYING", "DRYNESS", "OILY_SCALP"),
            List.of("NONE", "STUBBLE", "SHORT", "FULL"),
            List.of("PATCHY", "ITCHY", "DRY", "GREYING"),
            SKIN_TYPES, SKIN_TONES, SKIN_CONCERNS);

    private static final GenderOptions FEMALE = new GenderOptions(
            SIZES_XS_XXL, SIZES_XS_XXL, new Range(24, 40), new Range(3, 9),
            List.of("bustCm", "waistCm", "hipCm"),
            List.of("FITTED", "REGULAR", "LOOSE"),
            HAIR_TYPES, HAIR_LENGTHS,
            List.of("HAIR_FALL", "DANDRUFF", "FRIZZ", "SPLIT_ENDS", "COLOUR_TREATED", "DRYNESS", "OILY_SCALP"),
            List.of(), List.of(),
            SKIN_TYPES, SKIN_TONES, SKIN_CONCERNS);

    private static final GenderOptions NEUTRAL = new GenderOptions(
            SIZES_XS_XXL, List.of(), new Range(24, 44), new Range(3, 13),
            List.of("chestCm", "waistCm"),
            List.of("SLIM", "FITTED", "REGULAR", "RELAXED", "LOOSE"),
            HAIR_TYPES, HAIR_LENGTHS,
            List.of("HAIR_FALL", "THINNING", "DANDRUFF", "FRIZZ", "SPLIT_ENDS", "PREMATURE_GREYING",
                    "COLOUR_TREATED", "DRYNESS", "OILY_SCALP"),
            List.of(), List.of(),
            SKIN_TYPES, SKIN_TONES, SKIN_CONCERNS);

    /** MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY -> the options for that gender. */
    public static final Map<String, GenderOptions> BY_GENDER = Map.of(
            "MALE", MALE, "FEMALE", FEMALE, "OTHER", NEUTRAL, "PREFER_NOT_TO_SAY", NEUTRAL);
}
