package com.cxcordex.pennypilot.controller;

import com.cxcordex.pennypilot.dto.request.ChangePasswordRequest;
import com.cxcordex.pennypilot.dto.request.UpdateProfileRequest;
import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.dto.response.UserProfileResponse;
import com.cxcordex.pennypilot.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Authenticated user profile, photo, and password management")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "Get authenticated user's profile")
    public ResponseEntity<UserProfileResponse> getProfile() {
        return ResponseEntity.ok(profileService.getProfile());
    }

    @PutMapping
    @Operation(summary = "Update authenticated user's full name")
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(request));
    }

    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or replace compressed profile photo")
    public ResponseEntity<UserProfileResponse> uploadPhoto(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(profileService.uploadPhoto(file));
    }

    @GetMapping("/photo")
    @Operation(summary = "Retrieve authenticated user's profile photo bytes")
    public ResponseEntity<byte[]> getPhoto() {
        ProfileService.ProfilePhotoData photo = profileService.getPhoto();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .body(photo.bytes());
    }

    @DeleteMapping("/photo")
    @Operation(summary = "Remove authenticated user's profile photo")
    public ResponseEntity<UserProfileResponse> deletePhoto() {
        return ResponseEntity.ok(profileService.deletePhoto());
    }

    @PutMapping("/password")
    @Operation(summary = "Change authenticated user's password")
    public ResponseEntity<ApiMessageResponse> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return ResponseEntity.ok(profileService.changePassword(request));
    }
}
