package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.ChangePasswordRequest;
import com.shopeasy.userservice.dto.RegisterRequest;
import com.shopeasy.userservice.dto.UserResponse;
import com.shopeasy.userservice.entity.Role;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import com.shopeasy.userservice.event.UserEventPublisher;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.DuplicateResourceException;
import com.shopeasy.userservice.exception.ResourceNotFoundException;
import com.shopeasy.userservice.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)   // JUnit 5 + Mockito, no Spring, no database
class UserServiceTest {

    @Mock UserRepository userRepository;     // fake repositories
    @Mock RoleRepository roleRepository;
    @Mock AddressRepository addressRepository;
    @Mock StyleProfileRepository styleProfileRepository;
    @Mock UserPreferencesRepository preferencesRepository;
    @Mock UserPhotoRepository photoRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock UserEventPublisher eventPublisher;   // fake Kafka publisher
    @Mock EmailVerificationService emailVerificationService;
    @Mock RefreshTokenService refreshTokenService;
    @Mock TokenBlacklistService tokenBlacklistService;
    @InjectMocks UserService userService;    // the real service, given the fakes

    private RegisterRequest request(String email, String phone) {
        return new RegisterRequest(email, "Secret@123", "Veera", "Ch", phone, true);
    }

    @Test
    void register_success_hashesPasswordAssignsRoleAndSendsCode() {
        when(userRepository.existsByEmail("veera@test.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(new Role(1L, "ROLE_USER")));
        when(passwordEncoder.encode("Secret@123")).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);                      // pretend MySQL generated the id
            return u;
        });

        UserResponse res = userService.register(request("Veera@Test.com", "9876543210"));

        assertThat(res.id()).isEqualTo(1L);
        assertThat(res.email()).isEqualTo("veera@test.com");   // trimmed + lower-cased
        assertThat(res.roles()).containsExactly("ROLE_USER");
        assertThat(res.emailVerified()).isFalse();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("HASHED");  // not the plain password
        assertThat(saved.getValue().getTermsAcceptedAt()).isNotNull();       // consent recorded
        verify(emailVerificationService).sendCode(saved.getValue());         // verification code sent
    }

    @Test
    void register_duplicateEmail_throwsAndDoesNotSave() {
        when(userRepository.existsByEmail("veera@test.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(request("veera@test.com", "9876543210")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicatePhone_throwsAndDoesNotSave() {
        when(userRepository.existsByEmail("veera@test.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(request("veera@test.com", "9876543210")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void softDelete_anonymisesUserAndRemovesPersonalData() {
        User user = User.builder().id(5L).email("a@b.com").firstName("A").lastName("B").phone("9876543210")
                .passwordHash("x").build();
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        userService.softDelete(5L);

        assertThat(user.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(user.getDeletedAt()).isNotNull();
        assertThat(user.getEmail()).startsWith("deleted-5@");      // real email removed
        assertThat(user.getPhone()).isNull();
        verify(addressRepository).deleteByUserId(5L);
        verify(styleProfileRepository).deleteById(5L);
        verify(photoRepository).deleteById(5L);
        verify(refreshTokenService).revokeAll(5L);                 // logged out everywhere
        verify(userRepository).save(user);
    }

    @Test
    void getById_deletedUser_throwsNotFound() {
        User user = User.builder().id(7L).email("x@y.com").firstName("X").passwordHash("x")
                .status(UserStatus.DELETED).build();
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        assertThrows(ResourceNotFoundException.class, () -> userService.getById(7L));
    }

    @Test
    void changePassword_wrongCurrentPassword_throws() {
        User user = User.builder().id(3L).email("c@d.com").firstName("C").passwordHash("HASH").build();
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "HASH")).thenReturn(false);

        assertThrows(BadRequestException.class,
                () -> userService.changePassword(3L, new ChangePasswordRequest("wrong", "NewPass@123")));
        verify(userRepository, never()).save(any());
    }
}
