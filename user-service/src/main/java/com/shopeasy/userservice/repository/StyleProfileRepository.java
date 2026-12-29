package com.shopeasy.userservice.repository;

import com.shopeasy.userservice.entity.StyleProfile;
import org.springframework.data.jpa.repository.JpaRepository;

// The id is the user's id, so findById(userId) gives that user's profile
public interface StyleProfileRepository extends JpaRepository<StyleProfile, Long> {
}
