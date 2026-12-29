package com.shopeasy.userservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** Shopping and notification preferences: one row per user. Marketing is OFF unless the user opts in. */
@Entity
@Table(name = "user_preferences")
@Getter @Setter
@NoArgsConstructor
public class UserPreferences {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 5)
    private String language = "en";

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "favourite_categories")
    private String favouriteCategories;          // comma separated, e.g. "BEAUTY,ELECTRONICS"

    @Column(name = "order_updates", nullable = false) private boolean orderUpdates = true;
    @Column(name = "marketing_emails", nullable = false) private boolean marketingEmails;
    @Column(name = "sms_notifications", nullable = false) private boolean smsNotifications;
    @Column(name = "whatsapp_notifications", nullable = false) private boolean whatsappNotifications;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
