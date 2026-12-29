package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.StyleProfileRequest;
import com.shopeasy.userservice.dto.StyleProfileResponse;
import com.shopeasy.userservice.entity.StyleProfile;
import com.shopeasy.userservice.exception.FieldValidationException;
import com.shopeasy.userservice.repository.StyleProfileRepository;
import com.shopeasy.userservice.style.StyleOptions;
import com.shopeasy.userservice.style.StyleOptions.GenderOptions;
import com.shopeasy.userservice.style.StyleOptions.Range;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Size & beauty profile. The allowed values depend on the gender, e.g. a dress size or bust
 * measurement only for FEMALE, beard details only for MALE. All rules come from StyleOptions.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StyleProfileService {

    private final StyleProfileRepository repository;

    @Transactional(readOnly = true)
    public StyleProfileResponse get(Long userId) {
        return repository.findById(userId).map(StyleProfileService::toResponse).orElse(EMPTY);
    }

    @Transactional
    public StyleProfileResponse save(Long userId, StyleProfileRequest r) {
        GenderOptions o = StyleOptions.BY_GENDER.get(r.gender());
        Map<String, String> errors = new LinkedHashMap<>();
        String g = r.gender();

        oneOf(errors, "topSize", r.topSize(), o.topSizes(), g);
        oneOf(errors, "dressSize", r.dressSize(), o.dressSizes(), g);
        inRange(errors, "bottomWaist", r.bottomWaist(), o.bottomWaist());
        inRange(errors, "shoeSizeUk", r.shoeSizeUk(), o.shoeSizeUk());
        measurement(errors, "chestCm", r.chestCm(), o, g);
        measurement(errors, "bustCm", r.bustCm(), o, g);
        measurement(errors, "waistCm", r.waistCm(), o, g);
        measurement(errors, "hipCm", r.hipCm(), o, g);
        oneOf(errors, "fitPreference", r.fitPreference(), o.fitPreferences(), g);
        oneOf(errors, "hairType", r.hairType(), o.hairTypes(), g);
        oneOf(errors, "hairLength", r.hairLength(), o.hairLengths(), g);
        allOf(errors, "hairConcerns", r.hairConcerns(), o.hairConcerns(), g);
        oneOf(errors, "beardStyle", r.beardStyle(), o.beardStyles(), g);
        allOf(errors, "beardConcerns", r.beardConcerns(), o.beardConcerns(), g);
        oneOf(errors, "skinType", r.skinType(), o.skinTypes(), g);
        oneOf(errors, "skinTone", r.skinTone(), o.skinTones(), g);
        allOf(errors, "skinConcerns", r.skinConcerns(), o.skinConcerns(), g);
        if (!errors.isEmpty()) {
            throw new FieldValidationException(errors);
        }

        StyleProfile p = repository.findById(userId).orElseGet(StyleProfile::new);
        p.setUserId(userId);
        p.setGender(g);
        p.setHeightCm(r.heightCm());
        p.setTopSize(blank(r.topSize()));
        p.setDressSize(blank(r.dressSize()));
        p.setBottomWaist(r.bottomWaist());
        p.setShoeSizeUk(r.shoeSizeUk());
        p.setChestCm(r.chestCm());
        p.setBustCm(r.bustCm());
        p.setWaistCm(r.waistCm());
        p.setHipCm(r.hipCm());
        p.setFitPreference(blank(r.fitPreference()));
        p.setHairType(blank(r.hairType()));
        p.setHairLength(blank(r.hairLength()));
        p.setHairConcerns(join(r.hairConcerns()));
        p.setBeardStyle(blank(r.beardStyle()));
        p.setBeardConcerns(join(r.beardConcerns()));
        p.setSkinType(blank(r.skinType()));
        p.setSkinTone(blank(r.skinTone()));
        p.setSkinConcerns(join(r.skinConcerns()));
        StyleProfile saved = repository.saveAndFlush(p);
        log.info("Style profile saved userId={} gender={}", userId, g);   // no sizes in the log
        return toResponse(saved);
    }

    /** Privacy: the user can remove the whole profile at any time. */
    @Transactional
    public void delete(Long userId) {
        repository.deleteById(userId);
        log.info("Style profile deleted userId={}", userId);
    }

    // ---- rule helpers ----

    private static void oneOf(Map<String, String> errors, String field, String value, List<String> allowed, String gender) {
        if (blank(value) == null) return;
        if (allowed.isEmpty()) errors.put(field, "is not available for " + gender);
        else if (!allowed.contains(value)) errors.put(field, "must be one of " + String.join(", ", allowed));
    }

    private static void allOf(Map<String, String> errors, String field, List<String> values, List<String> allowed, String gender) {
        if (values == null || values.isEmpty()) return;
        if (allowed.isEmpty()) { errors.put(field, "is not available for " + gender); return; }
        List<String> wrong = values.stream().filter(v -> !allowed.contains(v)).toList();
        if (!wrong.isEmpty()) errors.put(field, "unknown values: " + String.join(", ", wrong));
    }

    private static void inRange(Map<String, String> errors, String field, Integer value, Range range) {
        if (value != null && (value < range.min() || value > range.max())) {
            errors.put(field, "must be between " + range.min() + " and " + range.max());
        }
    }

    private static void measurement(Map<String, String> errors, String field, Integer value, GenderOptions o, String gender) {
        if (value != null && !o.measurements().contains(field)) errors.put(field, "is not available for " + gender);
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s; }

    private static String join(List<String> list) {
        return list == null || list.isEmpty() ? null : String.join(",", new LinkedHashSet<>(list));
    }

    private static List<String> split(String s) {
        return s == null || s.isBlank() ? List.of() : List.of(s.split(","));
    }

    private static final StyleProfileResponse EMPTY = new StyleProfileResponse(null, null, null, null, null, null,
            null, null, null, null, null, null, null, List.of(), null, List.of(), null, null, List.of(), null);

    static StyleProfileResponse toResponse(StyleProfile p) {
        return new StyleProfileResponse(p.getGender(), p.getHeightCm(), p.getTopSize(), p.getDressSize(),
                p.getBottomWaist(), p.getShoeSizeUk(), p.getChestCm(), p.getBustCm(), p.getWaistCm(), p.getHipCm(),
                p.getFitPreference(), p.getHairType(), p.getHairLength(), split(p.getHairConcerns()),
                p.getBeardStyle(), split(p.getBeardConcerns()), p.getSkinType(), p.getSkinTone(),
                split(p.getSkinConcerns()), p.getUpdatedAt());
    }
}
