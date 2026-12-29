package com.shopeasy.userservice.entity;

import com.shopeasy.userservice.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder                      // lets us write User.builder().email("..").build()
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;          // BCrypt hash, never the plain password

    @Column(name = "first_name", nullable = false, length = 60)
    private String firstName;

    @Column(name = "last_name", length = 60)
    private String lastName;

    @Column(unique = true, length = 15)
    private String phone;

    @Column(name = "profile_image_url")
    private String profileImageUrl;

    @Enumerated(EnumType.STRING)          // saves "ACTIVE", not 0
    @Column(nullable = false, length = 20)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;        // true after the user confirms the 6-digit code

    @Column(name = "terms_accepted_at")
    private LocalDateTime termsAcceptedAt;          // when the user agreed to the Terms and Privacy Policy

    @Column(name = "privacy_policy_version", length = 20)
    private String privacyPolicyVersion;            // which version of the policy they agreed to

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @org.hibernate.annotations.CreationTimestamp      // Hibernate sets it on insert
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @org.hibernate.annotations.UpdateTimestamp        // Hibernate sets it on every update
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;      // set on soft delete

    @Version                              // stops two edits overwriting each other
    private Integer version;

    @ManyToMany(fetch = FetchType.EAGER)  // load roles together with the user
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    @Builder.Default
    private Set<Role> roles = new HashSet<>();
}