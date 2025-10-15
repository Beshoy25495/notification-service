package com.example.notification.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewsMessage implements Serializable {
    private Long categoryId;
    private String title;
    private String content;
    private LocalDateTime publishedAt;
}
