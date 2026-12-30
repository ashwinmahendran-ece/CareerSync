package com.placement.tracker.service;

public interface EmailService {
    void sendVerificationEmail(String toEmail, String name, String token);
    void sendPasswordResetEmail(String toEmail, String name, String token);
    void sendApplicationStatusUpdate(String toEmail, String studentName,
                                     String companyName, String role, String newStatus);
    void sendDriveRegistrationConfirmation(String toEmail, String studentName,
                                           String companyName, String role, String driveDate);
    void sendOfferCongratulatoryEmail(String toEmail, String studentName,
                                      String companyName, String role, Double ctc);
    void sendGenericEmail(String toEmail, String subject, String body);
}
