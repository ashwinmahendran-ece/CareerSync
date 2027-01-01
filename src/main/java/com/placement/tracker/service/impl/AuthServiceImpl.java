package com.placement.tracker.service.impl;

import com.placement.tracker.request.*;
import com.placement.tracker.dto.response.AuthResponse;
import com.placement.tracker.dto.response.MessageResponse;
import com.placement.tracker.entity.*;
import com.placement.tracker.enums.Role;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.DuplicateResourceException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.security.CustomUserDetails;
import com.placement.tracker.security.JwtUtils;
import com.placement.tracker.security.TokenBlocklistService;
import com.placement.tracker.service.AuthService;
import com.placement.tracker.service.EmailService;
import com.placement.tracker.util.TokenHashUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AdminRepository adminRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final TokenBlocklistService tokenBlocklistService;
    private final AuthenticationManager authenticationManager;
    private final EmailService emailService;

    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    @Value("${app.admin.registration-secret:}")
    private String adminRegistrationSecret;

    @Override
    public AuthResponse loginUser(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        UserDetails userDetails = (UserDetails) auth.getPrincipal();
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.getIsActive()) {
            throw new BadRequestException("Your account has been deactivated. Contact admin.");
        }

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        String accessToken = jwtUtils.generateTokenWithRole(user.getEmail(),
                user.getRole().name(), user.getId());
        String refreshToken = createRefreshToken(user);

        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Override
    @CacheEvict(value = {"adminDashboard"}, allEntries = true)
    public AuthResponse registerStudent(RegisterStudentRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered: " + request.getEmail());
        }
        if (studentRepository.findByRollNumber(request.getRollNumber()).isPresent()) {
            throw new DuplicateResourceException("Roll number already exists: " + request.getRollNumber());
        }

        String verificationToken = UUID.randomUUID().toString();

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_STUDENT)
                .isEmailVerified(false)
                .emailVerificationToken(TokenHashUtils.sha256(verificationToken))
                .emailVerificationExpiry(LocalDateTime.now().plusHours(24))
                .build();
        user = userRepository.save(user);

        Student student = Student.builder()
                .user(user)
                .rollNumber(request.getRollNumber())
                .department(request.getDepartment())
                .course(request.getCourse())
                .graduationYear(request.getGraduationYear())
                .batch(request.getBatch())
                .semester(request.getSemester())
                .cgpa(request.getCgpa())
                .tenthPercentage(request.getTenthPercentage())
                .twelfthPercentage(request.getTwelfthPercentage())
                .phoneNumber(request.getPhoneNumber())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .build();
        studentRepository.save(student);

        emailService.sendVerificationEmail(user.getEmail(), user.getName(), verificationToken);
        log.info("Student registered: {}", user.getEmail());

        String accessToken = jwtUtils.generateTokenWithRole(user.getEmail(), user.getRole().name(), user.getId());
        String refreshToken = createRefreshToken(user);
        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Override
    public AuthResponse registerAdmin(RegisterAdminRequest request) {
        enforceAdminRegistrationPolicy(request);

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email is already registered: " + request.getEmail());
        }
        if (adminRepository.existsByEmployeeId(request.getEmployeeId())) {
            throw new DuplicateResourceException("Employee ID already exists: " + request.getEmployeeId());
        }

        User user = User.builder()
                .name(request.getName())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.ROLE_ADMIN)
                .isEmailVerified(true)
                .build();
        user = userRepository.save(user);

        Admin admin = Admin.builder()
                .user(user)
                .employeeId(request.getEmployeeId())
                .designation(request.getDesignation())
                .department(request.getDepartment())
                .phoneNumber(request.getPhoneNumber())
                .build();
        adminRepository.save(admin);

        log.info("Admin registered: {}", user.getEmail());

        String accessToken = jwtUtils.generateTokenWithRole(user.getEmail(), user.getRole().name(), user.getId());
        String refreshToken = createRefreshToken(user);
        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String tokenHash = TokenHashUtils.sha256(request.getRefreshToken());
        RefreshToken stored = refreshTokenRepository.findByToken(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired refresh token."));

        if (Boolean.TRUE.equals(stored.getIsRevoked())) {
            // Reuse detection: revoke all tokens for this user
            refreshTokenRepository.revokeAllByUserId(stored.getUser().getId());
            log.warn("Refresh token reuse detected for user id {}", stored.getUser().getId());
            throw new BadRequestException("Refresh token has been revoked. Please log in again.");
        }

        if (stored.getExpiryDate().isBefore(Instant.now())) {
            stored.setIsRevoked(true);
            refreshTokenRepository.save(stored);
            throw new BadRequestException("Refresh token expired. Please log in again.");
        }

        User user = stored.getUser();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BadRequestException("Your account has been deactivated. Contact admin.");
        }

        // Rotate refresh token: revoke old token and issue a new one
        stored.setIsRevoked(true);
        refreshTokenRepository.save(stored);

        String newAccess = jwtUtils.generateTokenWithRole(user.getEmail(), user.getRole().name(), user.getId());
        String newRefresh = createRefreshToken(user);
        return buildAuthResponse(user, newAccess, newRefresh);
    }

    @Override
    public MessageResponse logout(String refreshToken, String accessToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            try {
                long remainingMs = jwtUtils.getRemainingValidityMillis(accessToken);
                tokenBlocklistService.blockToken(accessToken, remainingMs);
            } catch (Exception ignored) {
                // ignore malformed or already-expired access tokens on logout
            }
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            String tokenHash = TokenHashUtils.sha256(refreshToken);
            refreshTokenRepository.findByToken(tokenHash).ifPresent(rt -> {
                rt.setIsRevoked(true);
                refreshTokenRepository.save(rt);
            });
        } else {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof CustomUserDetails details) {
                refreshTokenRepository.revokeAllByUserId(details.getId());
            }
        }
        return MessageResponse.ok("Logged out successfully.");
    }

    @Override
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.getEmail().trim().toLowerCase()).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            user.setPasswordResetToken(TokenHashUtils.sha256(resetToken));
            user.setPasswordResetExpiry(LocalDateTime.now().plusHours(1));
            userRepository.save(user);
            emailService.sendPasswordResetEmail(user.getEmail(), user.getName(), resetToken);
        });
        return MessageResponse.ok("If the email is registered, a reset link has been sent.");
    }

    @Override
    @CacheEvict(value = {"userDetails"}, allEntries = true)
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenHashUtils.sha256(request.getToken());
        User user = userRepository.findByPasswordResetToken(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token."));

        if (user.getPasswordResetExpiry() == null || user.getPasswordResetExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Password reset token has expired.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordResetToken(null);
        user.setPasswordResetExpiry(null);
        refreshTokenRepository.revokeAllByUserId(user.getId());
        userRepository.save(user);

        return MessageResponse.ok("Password reset successfully. Please log in.");
    }

    @Override
    @CacheEvict(value = {"userDetails"}, allEntries = true)
    public MessageResponse verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException("Verification token is required.");
        }
        String tokenHash = TokenHashUtils.sha256(token);
        User user = userRepository.findByEmailVerificationToken(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid verification token."));

        if (user.getEmailVerificationExpiry() != null
                && user.getEmailVerificationExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Verification token has expired.");
        }

        user.setIsEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationExpiry(null);
        userRepository.save(user);

        return MessageResponse.ok("Email verified successfully.");
    }

    private void enforceAdminRegistrationPolicy(RegisterAdminRequest request) {
        long existingAdmins = userRepository.countByRole(Role.ROLE_ADMIN)
                + userRepository.countByRole(Role.ROLE_SUPER_ADMIN);
        if (existingAdmins == 0) {
            return; // Allow initial admin bootstrap
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAuthenticatedAdmin = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SUPER_ADMIN"));
        if (isAuthenticatedAdmin) {
            return;
        }

        if (adminRegistrationSecret != null && !adminRegistrationSecret.isBlank()
                && adminRegistrationSecret.equals(request.getRegistrationSecret())) {
            return;
        }

        throw new AccessDeniedException("Admin registration requires an existing admin or a valid registration secret.");
    }

    private String createRefreshToken(User user) {
        String rawToken = UUID.randomUUID().toString();
        RefreshToken rt = RefreshToken.builder()
                .token(TokenHashUtils.sha256(rawToken))
                .user(user)
                .expiryDate(Instant.now().plusMillis(refreshExpirationMs))
                .build();
        refreshTokenRepository.save(rt);
        return rawToken;
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresInSeconds(jwtUtils.getExpirationSeconds())
                .user(AuthResponse.UserSummary.builder()
                        .id(user.getId())
                        .name(user.getName())
                        .email(user.getEmail())
                        .role(user.getRole())
                        .profilePicture(user.getProfilePicture())
                        .build())
                .build();
    }
}
