package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.AdminUserResponse;
import com.shopeasy.userservice.dto.PageResponse;
import com.shopeasy.userservice.entity.Role;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.ResourceNotFoundException;
import com.shopeasy.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

/** Admin user management: search, view, block and unblock users. Only ROLE_ADMIN reaches these (SecurityConfig). */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminUserService {

    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserResponse> search(String q, String status, int page, int size) {
        UserStatus s = (status == null || status.isBlank()) ? null : parseStatus(status);
        String query = (q == null || q.isBlank()) ? null : q.trim();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("id").descending());
        return PageResponse.of(userRepository.search(query, s, pageable).map(AdminUserService::toResponse));
    }

    @Transactional(readOnly = true)
    public AdminUserResponse get(Long id) {
        return toResponse(load(id));
    }

    /** Rules: admins can't block themselves or other admins; deleted users can't be changed. */
    @CacheEvict(value = UserService.CACHE, key = "#userId")
    @Transactional
    public AdminUserResponse block(Long adminId, Long userId) {
        User user = load(userId);
        if (userId.equals(adminId)) throw new BadRequestException("You can't block your own account");
        if (isAdmin(user)) throw new BadRequestException("Admins can't be blocked here");
        if (user.getStatus() == UserStatus.DELETED) throw new BadRequestException("This account is deleted");
        user.setStatus(UserStatus.BLOCKED);
        userRepository.save(user);
        refreshTokenService.revokeAll(userId);            // can't get new tokens
        tokenBlacklistService.revokeAllForUser(userId);   // current tokens stop working now
        log.info("User blocked userId={} by adminId={}", userId, adminId);
        eventPublisher.publish("USER_BLOCKED", userId, user.getEmail());
        return toResponse(user);
    }

    @CacheEvict(value = UserService.CACHE, key = "#userId")
    @Transactional
    public AdminUserResponse unblock(Long adminId, Long userId) {
        User user = load(userId);
        if (user.getStatus() != UserStatus.BLOCKED) throw new BadRequestException("This account is not blocked");
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
        log.info("User unblocked userId={} by adminId={}", userId, adminId);
        eventPublisher.publish("USER_UNBLOCKED", userId, user.getEmail());
        return toResponse(user);
    }

    private User load(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private static boolean isAdmin(User u) {
        return u.getRoles().stream().anyMatch(r -> "ROLE_ADMIN".equals(r.getName()));
    }

    private static UserStatus parseStatus(String s) {
        try {
            return UserStatus.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Unknown status: " + s);
        }
    }

    static AdminUserResponse toResponse(User u) {
        return new AdminUserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(), u.getPhone(),
                u.getStatus().name(), u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()),
                u.isEmailVerified(), u.getCreatedAt(), u.getLastLoginAt());
    }
}
