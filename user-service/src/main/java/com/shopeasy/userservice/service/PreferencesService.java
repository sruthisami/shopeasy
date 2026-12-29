package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.PreferencesRequest;
import com.shopeasy.userservice.dto.PreferencesResponse;
import com.shopeasy.userservice.entity.UserPreferences;
import com.shopeasy.userservice.repository.UserPreferencesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

/** Language, currency, favourite categories and notification choices. Defaults: English, INR, no marketing. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PreferencesService {

    private final UserPreferencesRepository repository;

    @Transactional(readOnly = true)
    public PreferencesResponse get(Long userId) {
        return toResponse(repository.findById(userId).orElseGet(UserPreferences::new));
    }

    @Transactional
    public PreferencesResponse save(Long userId, PreferencesRequest r) {
        UserPreferences p = repository.findById(userId).orElseGet(UserPreferences::new);
        p.setUserId(userId);
        p.setLanguage(r.language());
        p.setCurrency(r.currency());
        p.setFavouriteCategories(r.favouriteCategories() == null || r.favouriteCategories().isEmpty()
                ? null : String.join(",", new LinkedHashSet<>(r.favouriteCategories())));
        p.setOrderUpdates(r.orderUpdates());
        p.setMarketingEmails(r.marketingEmails());
        p.setSmsNotifications(r.smsNotifications());
        p.setWhatsappNotifications(r.whatsappNotifications());
        log.info("Preferences saved userId={} marketingEmails={}", userId, r.marketingEmails());
        return toResponse(repository.save(p));
    }

    static PreferencesResponse toResponse(UserPreferences p) {
        List<String> cats = p.getFavouriteCategories() == null ? List.of() : List.of(p.getFavouriteCategories().split(","));
        return new PreferencesResponse(p.getLanguage(), p.getCurrency(), cats, p.isOrderUpdates(),
                p.isMarketingEmails(), p.isSmsNotifications(), p.isWhatsappNotifications());
    }
}
