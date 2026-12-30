package com.placement.tracker.service.impl;

import com.placement.tracker.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends transactional emails. All methods are @Async so the calling service
 * (e.g. AuthServiceImpl.registerStudent) doesn't block the HTTP response on
 * SMTP round-trip latency. Failures are logged, not thrown — a flaky mail
 * server should never fail a registration or status update.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String fromAddress;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    @Async
    public void sendVerificationEmail(String toEmail, String name, String token) {
        String link = frontendUrl + "/verify-email?token=" + token;
        String body = "<p>Hi " + name + ",</p>"
                + "<p>Welcome to PlaceTrack! Please verify your email to activate your account:</p>"
                + "<p><a href=\"" + link + "\">Verify Email</a></p>"
                + "<p>This link does not expire, but you won't be able to receive drive notifications until verified.</p>";
        sendHtml(toEmail, "Verify your PlaceTrack account", body);
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String name, String token) {
        String link = frontendUrl + "/reset-password?token=" + token;
        String body = "<p>Hi " + name + ",</p>"
                + "<p>We received a request to reset your password. This link expires in 1 hour:</p>"
                + "<p><a href=\"" + link + "\">Reset Password</a></p>"
                + "<p>If you didn't request this, you can safely ignore this email.</p>";
        sendHtml(toEmail, "Reset your PlaceTrack password", body);
    }

    @Override
    @Async
    public void sendApplicationStatusUpdate(String toEmail, String studentName,
                                            String companyName, String role, String newStatus) {
        String body = "<p>Hi " + studentName + ",</p>"
                + "<p>Your application status for <strong>" + role + "</strong> at <strong>"
                + companyName + "</strong> has been updated to:</p>"
                + "<p style=\"font-size:18px;font-weight:bold;\">" + newStatus.replace("_", " ") + "</p>"
                + "<p>Log in to PlaceTrack to view full details.</p>";
        sendHtml(toEmail, "Application Update: " + companyName + " — " + role, body);
    }

    @Override
    @Async
    public void sendDriveRegistrationConfirmation(String toEmail, String studentName,
                                                  String companyName, String role, String driveDate) {
        String body = "<p>Hi " + studentName + ",</p>"
                + "<p>You've successfully applied to <strong>" + role + "</strong> at <strong>"
                + companyName + "</strong>.</p>"
                + "<p>Drive date: " + driveDate + "</p>"
                + "<p>Good luck! Check the portal for round-wise updates.</p>";
        sendHtml(toEmail, "Application Confirmed: " + companyName, body);
    }

    @Override
    @Async
    public void sendOfferCongratulatoryEmail(String toEmail, String studentName,
                                             String companyName, String role, Double ctc) {
        String body = "<p>Dear " + studentName + ",</p>"
                + "<p>🎉 Congratulations! You've received an offer from <strong>" + companyName
                + "</strong> for the role of <strong>" + role + "</strong>"
                + (ctc != null ? " with a CTC of ₹" + ctc + " LPA." : ".") + "</p>"
                + "<p>Please log in to PlaceTrack to accept or decline the offer.</p>";
        sendHtml(toEmail, "🎉 Offer Received: " + companyName, body);
    }

    @Override
    @Async
    public void sendGenericEmail(String toEmail, String subject, String body) {
        sendHtml(toEmail, subject, body);
    }

    private void sendHtml(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to {} — subject: {}", to, subject);
        } catch (MessagingException ex) {
            // Intentionally swallowed: a mail server outage must not roll back
            // the surrounding @Transactional business operation (e.g. registration).
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
        }
    }
}
