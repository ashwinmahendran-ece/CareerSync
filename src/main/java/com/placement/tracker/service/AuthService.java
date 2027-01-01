package com.placement.tracker.service;

import com.placement.tracker.request.*;
import com.placement.tracker.dto.response.AuthResponse;
import com.placement.tracker.dto.response.MessageResponse;

public interface AuthService {
    AuthResponse loginUser(LoginRequest request);
    AuthResponse registerStudent(RegisterStudentRequest request);
    AuthResponse registerAdmin(RegisterAdminRequest request);
    AuthResponse refreshToken(RefreshTokenRequest request);
    MessageResponse logout(String refreshToken, String accessToken);
    MessageResponse forgotPassword(ForgotPasswordRequest request);
    MessageResponse resetPassword(ResetPasswordRequest request);
    MessageResponse verifyEmail(String token);
}
