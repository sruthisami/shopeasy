package com.shopeasy.userservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Size & beauty profile: one row per user (user_id is the primary key).
 * Which fields are allowed depends on the gender (see StyleOptions).
 * The *Concerns fields hold comma-separated codes, e.g. "HAIR_FALL,DANDRUFF".
 */
@Entity
@Table(name = "user_style_profiles")
@Getter @Setter
@NoArgsConstructor
public class StyleProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 20)
    private String gender;

    @Column(name = "height_cm") private Integer heightCm;
    @Column(name = "top_size", length = 5) private String topSize;
    @Column(name = "dress_size", length = 5) private String dressSize;
    @Column(name = "bottom_waist") private Integer bottomWaist;
    @Column(name = "shoe_size_uk") private Integer shoeSizeUk;
    @Column(name = "chest_cm") private Integer chestCm;
    @Column(name = "bust_cm") private Integer bustCm;
    @Column(name = "waist_cm") private Integer waistCm;
    @Column(name = "hip_cm") private Integer hipCm;
    @Column(name = "fit_preference", length = 20) private String fitPreference;

    @Column(name = "hair_type", length = 20) private String hairType;
    @Column(name = "hair_length", length = 20) private String hairLength;
    @Column(name = "hair_concerns") private String hairConcerns;
    @Column(name = "beard_style", length = 20) private String beardStyle;
    @Column(name = "beard_concerns") private String beardConcerns;

    @Column(name = "skin_type", length = 20) private String skinType;
    @Column(name = "skin_tone", length = 20) private String skinTone;
    @Column(name = "skin_concerns") private String skinConcerns;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
