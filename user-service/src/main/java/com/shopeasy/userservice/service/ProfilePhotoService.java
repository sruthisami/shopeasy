package com.shopeasy.userservice.service;

import com.shopeasy.userservice.entity.UserPhoto;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.ResourceNotFoundException;
import com.shopeasy.userservice.repository.UserPhotoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Profile photo: JPEG, PNG or WebP, up to 2 MB.
 * The file's first bytes ("magic numbers") are checked, not just its name or the browser's claim,
 * so a renamed .exe or script can't be uploaded as a "photo".
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProfilePhotoService {

    public static final long MAX_BYTES = 2L * 1024 * 1024;

    private final UserPhotoRepository repository;

    @CacheEvict(value = UserService.CACHE, key = "#userId")   // the profile's hasPhoto changes
    @Transactional
    public void upload(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Choose an image file");
        if (file.getSize() > MAX_BYTES) throw new BadRequestException("File is too large (max 2 MB)");
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Could not read the file");
        }
        String type = detectImageType(data);
        if (type == null) throw new BadRequestException("Only JPEG, PNG or WebP images are allowed");

        UserPhoto photo = repository.findById(userId).orElseGet(UserPhoto::new);
        photo.setUserId(userId);
        photo.setContentType(type);
        photo.setData(data);
        repository.save(photo);
        log.info("Profile photo saved userId={} type={} bytes={}", userId, type, data.length);
    }

    @Transactional(readOnly = true)
    public UserPhoto get(Long userId) {
        return repository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("No profile photo"));
    }

    @CacheEvict(value = UserService.CACHE, key = "#userId")
    @Transactional
    public void delete(Long userId) {
        repository.deleteById(userId);
        log.info("Profile photo removed userId={}", userId);
    }

    /** Returns the real image type from the file's first bytes, or null if it isn't an allowed image. */
    static String detectImageType(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
