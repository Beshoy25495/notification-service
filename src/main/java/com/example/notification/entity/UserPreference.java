package com.example.notification.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPreference {
    @Id
    private Long userId;
    private boolean enablePush = true;
    private boolean enableInApp = true;
}
