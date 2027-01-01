package com.placement.tracker.service.impl;

import com.placement.tracker.config.RabbitMQConfig;
import com.placement.tracker.dto.messaging.NotificationMessage;
import com.placement.tracker.dto.response.NotificationResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.entity.Notification;
import com.placement.tracker.entity.User;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.NotificationRepository;
import com.placement.tracker.repository.StudentRepository;
import com.placement.tracker.repository.UserRepository;
import com.placement.tracker.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.enabled:false}")
    private boolean rabbitMqEnabled;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   UserRepository userRepository,
                                   StudentRepository studentRepository,
                                   @Autowired(required = false) RabbitTemplate rabbitTemplate) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> getNotificationsForUser(Long userId, int page, int size) {
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(page, size));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countByUserIdAndIsRead(userId, false);
    }

    @Override
    public void markAllRead(Long userId) {
        notificationRepository.markAllReadByUserId(userId);
    }

    @Override
    public void markOneRead(Long notificationId, Long userId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        if (!n.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Notification", notificationId);
        }
        n.setIsRead(true);
        notificationRepository.save(n);
    }

    @Override
    public void sendNotification(Long userId, String title, String message, String type, Long referenceId) {
        if (rabbitMqEnabled && rabbitTemplate != null) {
            try {
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE_NAME,
                        RabbitMQConfig.NOTIFICATION_ROUTING_KEY,
                        NotificationMessage.builder()
                                .userId(userId)
                                .title(title)
                                .message(message)
                                .notificationType(type)
                                .referenceId(referenceId)
                                .build());
                return;
            } catch (Exception ex) {
                log.warn("RabbitMQ notification publish failed, falling back to direct save: {}", ex.getMessage());
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        Notification notification = Notification.builder()
                .user(user)
                .title(title)
                .message(message)
                .notificationType(type)
                .referenceId(referenceId)
                .build();
        notificationRepository.save(notification);
    }

    @Override
    public void broadcastToDepartment(String department, String title, String message, String type) {
        var students = (department == null || department.isBlank() || department.equalsIgnoreCase("ALL"))
                ? studentRepository.findAll()
                : studentRepository.findByDepartment(department, org.springframework.data.domain.Pageable.unpaged()).getContent();

        students.forEach(student -> sendNotification(
                student.getUser().getId(), title, message, type, null));
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .isRead(n.getIsRead())
                .notificationType(n.getNotificationType())
                .referenceId(n.getReferenceId())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
