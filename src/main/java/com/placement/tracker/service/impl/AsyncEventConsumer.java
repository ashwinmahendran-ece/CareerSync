package com.placement.tracker.service.impl;

import com.placement.tracker.config.RabbitMQConfig;
import com.placement.tracker.dto.messaging.EmailMessage;
import com.placement.tracker.dto.messaging.NotificationMessage;
import com.placement.tracker.entity.Notification;
import com.placement.tracker.entity.User;
import com.placement.tracker.repository.NotificationRepository;
import com.placement.tracker.repository.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ consumer for asynchronous email delivery and notification persistence.
 */
@Component
@ConditionalOnProperty(name = "app.rabbitmq.enabled", havingValue = "true")
@Slf4j
public class AsyncEventConsumer {

    private final JavaMailSender mailSender;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Value("${app.mail.from:noreply@placementtracker.com}")
    private String fromAddress;

    public AsyncEventConsumer(JavaMailSender mailSender,
                              NotificationRepository notificationRepository,
                              UserRepository userRepository) {
        this.mailSender = mailSender;
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.EMAIL_QUEUE)
    public void handleEmailMessage(EmailMessage msg) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(msg.getTo());
            helper.setSubject(msg.getSubject());
            helper.setText(msg.getHtmlBody(), true);
            mailSender.send(message);
            log.info("RabbitMQ email delivered to {}", msg.getTo());
        } catch (MessagingException ex) {
            log.error("Failed to send queued email to {}: {}", msg.getTo(), ex.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void handleNotificationMessage(NotificationMessage msg) {
        User user = userRepository.findById(msg.getUserId()).orElse(null);
        if (user == null) {
            return;
        }
        Notification notification = Notification.builder()
                .user(user)
                .title(msg.getTitle())
                .message(msg.getMessage())
                .notificationType(msg.getNotificationType())
                .referenceId(msg.getReferenceId())
                .build();
        notificationRepository.save(notification);
    }
}
