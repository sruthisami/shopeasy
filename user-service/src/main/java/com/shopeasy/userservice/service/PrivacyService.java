package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.DataExportResponse;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.repository.UserPhotoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Privacy: the user can download everything user-service stores about them (right of access). */
@Service
@RequiredArgsConstructor
@Slf4j
public class PrivacyService {

    private final UserService userService;
    private final AddressService addressService;
    private final StyleProfileService styleProfileService;
    private final PreferencesService preferencesService;
    private final UserPhotoRepository photoRepository;

    @Transactional(readOnly = true)
    public DataExportResponse export(Long userId) {
        User user = userService.findActive(userId);
        log.info("Data export userId={}", userId);
        return new DataExportResponse(LocalDateTime.now(), userService.toResponse(user),
                user.getTermsAcceptedAt(), user.getPrivacyPolicyVersion(), user.getLastLoginAt(),
                addressService.list(userId), styleProfileService.get(userId), preferencesService.get(userId),
                photoRepository.existsById(userId));
    }
}
