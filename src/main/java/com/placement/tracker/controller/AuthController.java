package com.placement.tracker.controller;

import com.placement.tracker.dto.response.ApiResponse;
import com.placement.tracker.dto.response.AuthResponse;
import com.placement.tracker.dto.response.MessageResponse;
import com.placement.tracker.request.*;
import com.placement.tracker.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Login, registration, JWT refresh rotation, logout blocklisting, and password reset")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and issue short-lived JWT access token + refresh token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Login successful", authService.loginUser(request)));
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new student account")
    public ResponseEntity<ApiResponse<AuthResponse>> registerStudent(@Valid @RequestBody RegisterStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Student registered successfully", authService.registerStudent(request)));
    }

    @PostMapping("/register/admin")
    @Operation(summary = "Register a new admin account (bootstrap or authorized admin/secret)")
    public ResponseEntity<ApiResponse<AuthResponse>> registerAdmin(@Valid @RequestBody RegisterAdminRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Admin registered successfully", authService.registerAdmin(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new access token")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", authService.refreshToken(request)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token and blocklist current access token")
    public ResponseEntity<ApiResponse<MessageResponse>> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) RefreshTokenRequest request) {
        String refreshToken = request == null ? null : request.getRefreshToken();
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer "))
                ? authHeader.substring(7) : null;
        MessageResponse res = authService.logout(refreshToken, accessToken);
        return ResponseEntity.ok(ApiResponse.ok(res.getMessage(), res));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset email")
    public ResponseEntity<ApiResponse<MessageResponse>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        MessageResponse res = authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.ok(res.getMessage(), res));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using a valid reset token")
    public ResponseEntity<ApiResponse<MessageResponse>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        MessageResponse res = authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok(res.getMessage(), res));
    }

    @GetMapping("/verify-email")
    @Operation(summary = "Verify student email address using verification token")
    public ResponseEntity<ApiResponse<MessageResponse>> verifyEmail(@RequestParam String token) {
        MessageResponse res = authService.verifyEmail(token);
        return ResponseEntity.ok(ApiResponse.ok(res.getMessage(), res));
    }
}
