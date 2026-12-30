package com.placement.tracker.service;

import com.placement.tracker.dto.response.NotificationResponse;
import com.placement.tracker.dto.response.PagedResponse;

public interface NotificationService {
    PagedResponse<NotificationResponse> getNotificationsForUser(Long userId, int page, int size);
    long countUnread(Long userId);
    void markAllRead(Long userId);
    void markOneRead(Long notificationId, Long userId);
    void sendNotification(Long userId, String title, String message, String type, Long referenceId);
    void broadcastToDepartment(String department, String title, String message, String type);
}
