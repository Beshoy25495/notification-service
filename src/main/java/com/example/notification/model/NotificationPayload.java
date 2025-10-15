package com.example.notification.model;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationPayload {
    private Long userId;
    private String title;
    private String message;
    private Long notificationId;
}
