package com.cxcordex.pennypilot.controller;

import com.cxcordex.pennypilot.dto.request.LoginRequest;
import com.cxcordex.pennypilot.dto.request.ResendVerificationRequest;
import com.cxcordex.pennypilot.dto.request.SignupRequest;
import com.cxcordex.pennypilot.dto.request.VerifyEmailRequest;
import com.cxcordex.pennypilot.dto.response.ApiMessageResponse;
import com.cxcordex.pennypilot.dto.response.AuthResponse;
import com.cxcordex.pennypilot.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Registration, login, and email verification endpoints")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    @Operation(summary = "Register a new PennyPilot user")
    public ResponseEntity<AuthResponse> signup(
            @Valid @RequestBody SignupRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.signup(request, extractClientIp(httpRequest)));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue JWT token")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(authService.login(request, extractClientIp(httpRequest)));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify user email address using verification token")
    public ResponseEntity<ApiMessageResponse> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        return ResponseEntity.ok(authService.verifyEmail(request.getToken()));
    }

    @PostMapping("/resend-verification")
    @Operation(summary = "Resend email verification message")
    public ResponseEntity<ApiMessageResponse> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        return ResponseEntity.ok(authService.resendVerification(request));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
