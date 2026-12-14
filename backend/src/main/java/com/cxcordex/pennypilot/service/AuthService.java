package com.cxcordex.pennypilot.service;

import com.cxcordex.pennypilot.dto.request.LoginRequest;
import com.cxcordex.pennypilot.dto.request.ResendVerificationRequest;
import com.cxcordex.pennypilot.dto.request.SignupRequest;
import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.dto.response.AuthResponse;
import com.cxcordex.pennypilot.entity.UserEntity;
import com.cxcordex.pennypilot.exception.BadRequestException;
import com.cxcordex.pennypilot.exception.DuplicateResourceException;
import com.cxcordex.pennypilot.exception.EmailDeliveryException;
import com.cxcordex.pennypilot.exception.UnauthorizedException;
import com.cxcordex.pennypilot.mapper.EntityMapper;
import com.cxcordex.pennypilot.repository.UserRepository;
import com.cxcordex.pennypilot.security.JwtTokenProvider;
import com.cxcordex.pennypilot.security.RateLimiterService;
import com.cxcordex.pennypilot.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Duration AUTH_WINDOW = Duration.ofMinutes(1);
    private static final Duration VERIFY_WINDOW = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CategoryService categoryService;
    private final EmailService emailService;
    private final RateLimiterService rateLimiterService;
    private final EntityMapper mapper;

    @Transactional
    public AuthResponse signup(SignupRequest request, String clientIp) {
        rateLimiterService.checkLimit(
                "signup",
                clientIp != null ? clientIp : "unknown",
                10,
                AUTH_WINDOW,
                "Too many signup attempts. Please wait a minute and try again."
        );

        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        String verificationToken = UUID.randomUUID().toString();
        UserEntity user = UserEntity.builder()
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .emailVerified(false)
                .verificationToken(verificationToken)
                .verificationTokenExpiresAt(Instant.now().plus(Duration.ofHours(24)))
                .build();

        UserEntity saved = userRepository.save(user);
        categoryService.seedDefaultCategories(saved);

        try {
            emailService.trySendVerificationEmail(saved.getEmail(), saved.getFullName(), verificationToken);
        } catch (EmailDeliveryException ex) {
            log.warn("Account created for {} but verification email could not be sent: {}",
                    saved.getEmail(), ex.getMessage());
        }

        UserPrincipal principal = new UserPrincipal(saved);
        String jwt = jwtTokenProvider.generateToken(principal);

        return AuthResponse.builder()
                .token(jwt)
                .tokenType("Bearer")
                .expiresInMs(jwtTokenProvider.getExpirationMs())
                .user(mapper.toUserProfileResponse(saved))
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String clientIp) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        rateLimiterService.checkLimit(
                "login",
                (clientIp != null ? clientIp : "unknown") + ":" + normalizedEmail,
                15,
                AUTH_WINDOW,
                "Too many login attempts. Please wait a minute before trying again."
        );

        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        UserPrincipal principal = new UserPrincipal(user);
        String jwt = jwtTokenProvider.generateToken(principal);

        return AuthResponse.builder()
                .token(jwt)
                .tokenType("Bearer")
                .expiresInMs(jwtTokenProvider.getExpirationMs())
                .user(mapper.toUserProfileResponse(user))
                .build();
    }

    @Transactional
    public ApiMessageResponse verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException("Verification token is required.");
        }
        UserEntity user = userRepository.findByVerificationToken(token.trim())
                .orElseThrow(() -> new BadRequestException("Invalid or already used verification token."));

        if (user.getVerificationTokenExpiresAt() != null
                && user.getVerificationTokenExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Verification token has expired. Please request a new one.");
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiresAt(null);
        userRepository.save(user);

        return ApiMessageResponse.builder()
                .success(true)
                .message("Email address verified successfully.")
                .build();
    }

    @Transactional
    public ApiMessageResponse resendVerification(ResendVerificationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        rateLimiterService.checkLimit(
                "resend-verify",
                normalizedEmail,
                3,
                VERIFY_WINDOW,
                "Too many verification requests. Please try again later."
        );

        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null) {
            return ApiMessageResponse.builder()
                    .success(true)
                    .message("If an unverified account exists for this email, a verification link has been sent.")
                    .build();
        }
        if (user.isEmailVerified()) {
            return ApiMessageResponse.builder()
                    .success(true)
                    .message("This email address is already verified.")
                    .build();
        }

        String token = UUID.randomUUID().toString();
        user.setVerificationToken(token);
        user.setVerificationTokenExpiresAt(Instant.now().plus(Duration.ofHours(24)));
        userRepository.save(user);

        boolean sent = emailService.trySendVerificationEmail(user.getEmail(), user.getFullName(), token);
        String msg = sent
                ? "Verification email sent. Please check your inbox."
                : "Email delivery is not configured in this environment (EMAIL_PROVIDER=none).";

        return ApiMessageResponse.builder()
                .success(sent)
                .message(msg)
                .build();
    }
}
