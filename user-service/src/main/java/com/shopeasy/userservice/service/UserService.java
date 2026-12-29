package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.*;
import com.shopeasy.userservice.entity.Role;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.*;
import com.shopeasy.userservice.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service                    // business-logic layer
@RequiredArgsConstructor    // Lombok: constructor injection for the final fields
@Slf4j                      // Lombok: gives us "log" (SLF4J)
public class UserService {

    /** Redis cache for GET /users/me. Key: user-profile::<id> */
    public static final String CACHE = "user-profile";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserEventPublisher eventPublisher;   // Kafka
    private final EmailVerificationService emailVerificationService;
    private final AddressRepository addressRepository;
    private final StyleProfileRepository styleProfileRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final UserPhotoRepository photoRepository;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;

    @Value("${app.privacy.policy-version:2026-12}")
    private String privacyPolicyVersion;

    /** Rule: unique email and phone, BCrypt password, default role ROLE_USER, consent recorded, code emailed. */
    @Transactional
    public UserResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String phone = req.phone().trim();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered: " + email);
        }
        if (userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Phone already registered: " + phone);
        }

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("ROLE_USER missing - check Flyway V1"));

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(req.password()))   // never store plain text
                .firstName(req.firstName().trim())
                .lastName(req.lastName().trim())
                .phone(phone)
                .termsAcceptedAt(LocalDateTime.now())                   // privacy: record the consent
                .privacyPolicyVersion(privacyPolicyVersion)
                .build();
        user.getRoles().add(userRole);

        User saved = userRepository.save(user);
        log.info("User registered id={}", saved.getId());   // logs the id, never the password
        eventPublisher.publish("USER_REGISTERED", saved.getId(), saved.getEmail());
        emailVerificationService.sendCode(saved);             // 6-digit code to confirm the email
        return toResponse(saved);
    }

    @Cacheable(value = CACHE, key = "#id")          // Redis key: user-profile::<id>. Hit = no SQL
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return toResponse(findActive(id));
    }

    /** Rule: deleted users can't be edited; a new phone must be unique. */
    @CacheEvict(value = CACHE, key = "#id")         // remove the old copy after editing
    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest req) {
        User user = findActive(id);
        String phone = req.phone().trim();
        if (!Objects.equals(phone, user.getPhone()) && userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("Phone already registered: " + phone);
        }
        user.setFirstName(req.firstName().trim());
        user.setLastName(req.lastName().trim());
        user.setPhone(phone);
        log.info("User profile updated id={}", id);
        User saved = userRepository.save(user);
        eventPublisher.publish("USER_UPDATED", saved.getId(), saved.getEmail());
        return toResponse(saved);
    }

    /**
     * Privacy (right to erasure): the account is closed and personal data is removed.
     * The row stays (other services may point to the id) but name, email and phone are anonymised,
     * and addresses, size & beauty profile, preferences and photo are deleted.
     * The same email can then be used to register again.
     */
    @CacheEvict(value = CACHE, key = "#id")
    @Transactional
    public void softDelete(Long id) {
        User user = findActive(id);
        String originalEmail = user.getEmail();

        addressRepository.deleteByUserId(id);
        styleProfileRepository.deleteById(id);
        preferencesRepository.deleteById(id);
        photoRepository.deleteById(id);

        user.setStatus(UserStatus.DELETED);
        user.setDeletedAt(LocalDateTime.now());
        user.setEmail("deleted-" + id + "@deleted.shopeasy.invalid");
        user.setFirstName("Deleted");
        user.setLastName("User");
        user.setPhone(null);
        user.setEmailVerified(false);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));   // nobody knows it
        userRepository.save(user);

        refreshTokenService.revokeAll(id);              // log out everywhere
        tokenBlacklistService.revokeAllForUser(id);
        log.info("User deleted and anonymised id={}", id);
        eventPublisher.publish("USER_DELETED", id, originalEmail);
    }

    /** Rule: the current password must be correct; the new one is BCrypt-hashed. Other devices are logged out. */
    @Transactional
    public void changePassword(Long id, ChangePasswordRequest req) {
        User user = findActive(id);
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current one");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        refreshTokenService.revokeAll(id);              // other devices can't stay logged in
        log.info("Password changed userId={}", id);
        eventPublisher.publish("PASSWORD_CHANGED", user.getId(), user.getEmail());
    }

    // A deleted user is treated as "not found"
    public User findActive(Long id) {
        return userRepository.findById(id)
                .filter(u -> u.getStatus() != UserStatus.DELETED)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    // Entity -> DTO (the password hash is never copied)
    public UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(),
                u.getPhone(), u.getStatus().name(),
                u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                u.isEmailVerified(), photoRepository.existsById(u.getId()),
                u.getCreatedAt());
    }
}
