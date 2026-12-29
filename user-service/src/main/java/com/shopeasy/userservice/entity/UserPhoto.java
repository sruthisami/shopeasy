package com.shopeasy.userservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** The user's profile photo, stored as bytes (max 2 MB, JPEG/PNG/WebP only). */
@Entity
@Table(name = "user_photos")
@Getter @Setter
@NoArgsConstructor
public class UserPhoto {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;                  // image/jpeg, image/png or image/webp

    @Lob
    @Basic(fetch = FetchType.LAZY)               // only load the bytes when they are needed
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
