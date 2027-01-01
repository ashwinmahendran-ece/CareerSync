package com.placement.tracker.service.impl;

import com.placement.tracker.config.RabbitMQConfig;
import com.placement.tracker.dto.messaging.EmailMessage;
import com.placement.tracker.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Sends transactional emails asynchronously via RabbitMQ when enabled,
 * falling back to Spring @Async + JavaMailSender.
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final RabbitTemplate rabbitTemplate;

    @Value("${app.mail.from:noreply@placementtracker.com}")
    private String fromAddress;

    @Value("${app.frontend.url:http://localhost:5147}")
    private String frontendUrl;

    @Value("${app.rabbitmq.enabled:false}")
    private boolean rabbitMqEnabled;

    public EmailServiceImpl(JavaMailSender mailSender,
                            @Autowired(required = false) RabbitTemplate rabbitTemplate) {
        this.mailSender = mailSender;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    @Async
    public void sendVerificationEmail(String toEmail, String name, String token) {
        String baseUrl = frontendUrl.split(",")[0].trim();
        String link = baseUrl + "/verify-email?token=" + token;
        String body = "<p>Hi " + name + ",</p>"
                + "<p>Welcome to PlaceTrack. Please verify your email to activate your account:</p>"
                + "<p><a href=\"" + link + "\">Verify Email</a></p>"
                + "<p>This link expires in 24 hours.</p>";
        dispatch(toEmail, "Verify your PlaceTrack account", body);
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String name, String token) {
        String baseUrl = frontendUrl.split(",")[0].trim();
        String link = baseUrl + "/reset-password?token=" + token;
        String body = "<p>Hi " + name + ",</p>"
                + "<p>We received a request to reset your password. This link expires in 1 hour:</p>"
                + "<p><a href=\"" + link + "\">Reset Password</a></p>"
                + "<p>If you did not request this, you can safely ignore this email.</p>";
        dispatch(toEmail, "Reset your PlaceTrack password", body);
    }

    @Override
    @Async
    public void sendApplicationStatusUpdate(String toEmail, String studentName,
                                            String companyName, String role, String newStatus) {
        String body = "<p>Hi " + studentName + ",</p>"
                + "<p>Your application status for <strong>" + role + "</strong> at <strong>"
                + companyName + "</strong> has been updated to:</p>"
                + "<p style=\"font-weight:bold;\">" + newStatus.replace("_", " ") + "</p>"
                + "<p>Sign in to PlaceTrack to view full details.</p>";
        dispatch(toEmail, "Application Update: " + companyName + " - " + role, body);
    }

    @Override
    @Async
    public void sendDriveRegistrationConfirmation(String toEmail, String studentName,
                                                  String companyName, String role, String driveDate) {
        String body = "<p>Hi " + studentName + ",</p>"
                + "<p>You have successfully applied to <strong>" + role + "</strong> at <strong>"
                + companyName + "</strong>.</p>"
                + "<p>Drive date: " + driveDate + "</p>"
                + "<p>Check the portal for round-wise updates.</p>";
        dispatch(toEmail, "Application Confirmed: " + companyName, body);
    }

    @Override
    @Async
    public void sendOfferCongratulatoryEmail(String toEmail, String studentName,
                                             String companyName, String role, Double ctc) {
        String body = "<p>Dear " + studentName + ",</p>"
                + "<p>Congratulations. You have received an offer from <strong>" + companyName
                + "</strong> for the role of <strong>" + role + "</strong>"
                + (ctc != null ? " with a CTC of INR " + ctc + " LPA." : ".") + "</p>"
                + "<p>Please sign in to PlaceTrack to accept or decline the offer.</p>";
        dispatch(toEmail, "Offer Received: " + companyName, body);
    }

    @Override
    @Async
    public void sendGenericEmail(String toEmail, String subject, String body) {
        dispatch(toEmail, subject, body);
    }

    private void dispatch(String to, String subject, String htmlBody) {
        if (rabbitMqEnabled && rabbitTemplate != null) {
            try {
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE_NAME,
                        RabbitMQConfig.EMAIL_ROUTING_KEY,
                        EmailMessage.builder().to(to).subject(subject).htmlBody(htmlBody).build());
                return;
            } catch (Exception ex) {
                log.warn("RabbitMQ email publish failed, falling back to direct SMTP: {}", ex.getMessage());
            }
        }
        sendHtml(to, subject, htmlBody);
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
            log.info("Email sent to {} - subject: {}", to, subject);
        } catch (MessagingException ex) {
            log.error("Failed to send email to {}: {}", to, ex.getMessage());
        }
    }
}
