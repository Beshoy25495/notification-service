package com.example.notification.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String title;
    @Column(length = 2000)
    private String message;
    private String channel;
    private boolean readStatus;
    private Long categoryId;
    private LocalDateTime createdAt;
}
