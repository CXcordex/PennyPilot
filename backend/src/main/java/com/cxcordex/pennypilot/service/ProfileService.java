package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.request.ChangePasswordRequest;
import com.cxcordex.pennypilot.dto.request.UpdateProfileRequest;
import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.dto.response.UserProfileResponse;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.exception.BadRequestException;
import com.cxcordex.pennypilot.exception.ResourceNotFoundException;
import com.cxcordex.pennypilot.mapper.EntityMapper;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.SecurityUtils;
import com.cxcordex.pennypilot.util.ImageProcessingUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile() {
        UserEntity user = getCurrentUser();
        return mapper.toUserProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UpdateProfileRequest request) {
        UserEntity user = getCurrentUser();
        user.setFullName(request.getFullName().trim());
        UserEntity saved = userRepository.saveAndFlush(user);
        return mapper.toUserProfileResponse(saved);
    }

    @Transactional
    public UserProfileResponse uploadPhoto(MultipartFile file) {
        byte[] compressedJpeg = ImageProcessingUtil.validateAndCompressProfileImage(file);
        UserEntity user = getCurrentUser();
        user.setProfileImage(compressedJpeg);
        user.setProfileImageContentType("image/jpeg");
        UserEntity saved = userRepository.saveAndFlush(user);
        return mapper.toUserProfileResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProfilePhotoData getPhoto() {
        UserEntity user = getCurrentUser();
        if (user.getProfileImage() == null || user.getProfileImage().length == 0) {
            throw new ResourceNotFoundException("No profile photo uploaded.");
        }
        String contentType = user.getProfileImageContentType() != null
                ? user.getProfileImageContentType()
                : "image/jpeg";
        return new ProfilePhotoData(user.getProfileImage(), contentType);
    }

    @Transactional
    public UserProfileResponse deletePhoto() {
        UserEntity user = getCurrentUser();
        user.setProfileImage(null);
        user.setProfileImageContentType(null);
        UserEntity saved = userRepository.saveAndFlush(user);
        return mapper.toUserProfileResponse(saved);
    }

    @Transactional
    public ApiMessageResponse changePassword(ChangePasswordRequest request) {
        UserEntity user = getCurrentUser();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        return ApiMessageResponse.builder()
                .success(true)
                .message("Password updated successfully.")
                .build();
    }

    private UserEntity getCurrentUser() {
        Long userId = securityUtils.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    public record ProfilePhotoData(byte[] bytes, String contentType) {
    }
}
