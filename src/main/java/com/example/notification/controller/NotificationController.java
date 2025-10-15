package com.example.notification.controller;

import com.example.notification.entity.Notification;
import com.example.notification.model.NewsMessage;
import com.example.notification.service.NewsPublisher;
import com.example.notification.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class NotificationController {

    private final NotificationService notificationService;
    private final NewsPublisher newsPublisher;

    public NotificationController(NotificationService notificationService, NewsPublisher newsPublisher) {
        this.notificationService = notificationService;
        this.newsPublisher = newsPublisher;
    }

    @PostMapping("/notifications/send")
    public ResponseEntity<String> send(@RequestParam Long userId,
                                       @RequestParam String title,
                                       @RequestParam String message) {
        notificationService.sendToUser(userId, title, message);
        return ResponseEntity.ok("Queued for user " + userId);
    }

    @PostMapping("/notifications/broadcast")
    public ResponseEntity<String> broadcast(@RequestBody List<Long> userIds,
                                            @RequestParam String title,
                                            @RequestParam String message) {
        notificationService.broadcast(userIds, title, message);
        return ResponseEntity.ok("Broadcast queued for " + userIds.size() + " users");
    }

    @GetMapping("/notifications/user/{userId}")
    public List<Notification> getRecent(@PathVariable Long userId) {
        return notificationService.getRecent(userId);
    }

    @PostMapping("/news/publish")
    public ResponseEntity<String> publishNews(@RequestParam Long categoryId,
                                              @RequestParam String title,
                                              @RequestParam String content) {
        newsPublisher.publish(NewsMessage.builder()
                .categoryId(categoryId)
                .title(title)
                .content(content).build());
        return ResponseEntity.ok("News published to category " + categoryId);
    }
}
