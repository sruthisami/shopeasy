package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.dto.*;
import com.shopeasy.userservice.entity.UserPhoto;
import com.shopeasy.userservice.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Everything about "me": profile, password, email verification, photo, size & beauty, preferences, privacy. */
@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final EmailVerificationService emailVerificationService;
    private final ProfilePhotoService photoService;
    private final StyleProfileService styleProfileService;
    private final PreferencesService preferencesService;
    private final PrivacyService privacyService;

    // The user id comes from the verified token ("sub" claim), never from the URL
    private Long me(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }

    // ---------- profile ----------
    @GetMapping                                            // view my details (Redis-cached)
    public UserResponse get(@AuthenticationPrincipal Jwt jwt) {
        return userService.getById(me(jwt));
    }

    @PutMapping                                            // edit my details
    public UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(me(jwt), request);
    }

    @DeleteMapping                                         // delete my account (personal data is removed)
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt) {
        userService.softDelete(me(jwt));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/password")                             // change password
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(me(jwt), request);
        return ResponseEntity.noContent().build();
    }

    // ---------- email verification ----------
    @PostMapping("/email-verification")                    // send a new code (429 if within a minute)
    public ResponseEntity<MessageResponse> resendCode(@AuthenticationPrincipal Jwt jwt) {
        emailVerificationService.resend(me(jwt));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new MessageResponse("A new code has been sent"));
    }

    @PostMapping("/email-verification/confirm")            // confirm with the 6-digit code
    public UserResponse confirmEmail(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VerifyEmailRequest request) {
        emailVerificationService.confirm(me(jwt), request.code());
        return userService.getById(me(jwt));
    }

    // ---------- profile photo ----------
    @PutMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploadPhoto(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
        photoService.upload(me(jwt), file);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/photo")
    public ResponseEntity<byte[]> photo(@AuthenticationPrincipal Jwt jwt) {
        UserPhoto photo = photoService.get(me(jwt));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .cacheControl(CacheControl.noStore())               // personal image: don't cache in shared caches
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getData());
    }

    @DeleteMapping("/photo")
    public ResponseEntity<Void> deletePhoto(@AuthenticationPrincipal Jwt jwt) {
        photoService.delete(me(jwt));
        return ResponseEntity.noContent().build();
    }

    // ---------- size & beauty profile ----------
    @GetMapping("/style-profile")
    public StyleProfileResponse styleProfile(@AuthenticationPrincipal Jwt jwt) {
        return styleProfileService.get(me(jwt));
    }

    @PutMapping("/style-profile")
    public StyleProfileResponse saveStyleProfile(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody StyleProfileRequest request) {
        return styleProfileService.save(me(jwt), request);
    }

    @DeleteMapping("/style-profile")                        // privacy: clear the whole profile
    public ResponseEntity<Void> deleteStyleProfile(@AuthenticationPrincipal Jwt jwt) {
        styleProfileService.delete(me(jwt));
        return ResponseEntity.noContent().build();
    }

    // ---------- preferences ----------
    @GetMapping("/preferences")
    public PreferencesResponse preferences(@AuthenticationPrincipal Jwt jwt) {
        return preferencesService.get(me(jwt));
    }

    @PutMapping("/preferences")
    public PreferencesResponse savePreferences(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesRequest request) {
        return preferencesService.save(me(jwt), request);
    }

    // ---------- privacy ----------
    @GetMapping("/export")                                 // download all my data as a JSON file
    public ResponseEntity<DataExportResponse> export(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"shopeasy-my-data.json\"")
                .cacheControl(CacheControl.noStore())
                .body(privacyService.export(me(jwt)));
    }
}
