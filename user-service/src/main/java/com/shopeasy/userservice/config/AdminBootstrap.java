package com.shopeasy.userservice.config;

import com.shopeasy.userservice.entity.Role;
import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.repository.RoleRepository;
import com.shopeasy.userservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Creates the first admin account at startup, but ONLY when ADMIN_EMAIL and ADMIN_PASSWORD are set
 * (docker-compose sets dev values). No password is ever written in the code or in a Flyway script.
 * If the user already exists, it just makes sure they have ROLE_ADMIN.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            return;                                    // nothing configured: no admin is created
        }
        String email = adminEmail.trim().toLowerCase();
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseThrow();
        Role userRole = roleRepository.findByName("ROLE_USER").orElseThrow();
        User admin = userRepository.findByEmail(email).orElseGet(() -> User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(adminPassword))
                .firstName("Admin")
                .lastName("User")
                .emailVerified(true)
                .termsAcceptedAt(LocalDateTime.now())
                .build());
        boolean isNew = admin.getId() == null;
        admin.getRoles().add(userRole);
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        log.info("Admin account {} ({})", isNew ? "created" : "checked", email);
    }
}
