package com.example.notification.service;

import com.example.notification.entity.Notification;
import com.example.notification.entity.UserPreference;
import com.example.notification.model.NotificationPayload;
import com.example.notification.repository.NotificationRepository;
import com.example.notification.repository.UserPreferenceRepository;
import com.example.notification.repository.LogTraceRepository;
import com.example.notification.entity.LogTrace;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepo;
    private final UserPreferenceRepository prefRepo;
    private final NotificationSenderQueue queue;
    private final LogTraceRepository logRepo;

    public NotificationService(NotificationRepository notificationRepo,
                               UserPreferenceRepository prefRepo,
                               NotificationSenderQueue queue,
                               LogTraceRepository logRepo) {
        this.notificationRepo = notificationRepo;
        this.prefRepo = prefRepo;
        this.queue = queue;
        this.logRepo = logRepo;
    }

    @CircuitBreaker(name = "notificationService", fallbackMethod = "fallbackSave")
    @RateLimiter(name = "notificationRateLimiter")
    public Notification sendToUser(Long userId, String title, String message) {
        Notification notif = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .channel("IN_APP")
                .readStatus(false)
                .createdAt(LocalDateTime.now()).build();
        notificationRepo.save(notif);

        logRepo.save(LogTrace.builder()
                .userId(userId)
                .notificationId(notif.getId())
                .action("ENQUEUED")
                .details("Enqueued for user " + userId)
                .createdAt(LocalDateTime.now()).build());

        UserPreference pref = prefRepo.findById(userId).orElse(new UserPreference(userId, false, true));
        if (pref.isEnablePush()) {
            MDC.put("userId", String.valueOf(userId));
            MDC.put("notificationId", String.valueOf(notif.getId()));
            queue.enqueue(new NotificationPayload(userId, title, message, notif.getId()));
            MDC.clear();
        }
        return notif;
    }

    public List<Notification> getRecent(Long userId) {
        return notificationRepo.findTop50ByUserIdOrderByCreatedAtDesc(userId);
    }

    public void broadcast(List<Long> userIds, String title, String message) {
        for (Long uid : userIds) {
            sendToUser(uid, title, message);
        }
    }

    public Notification fallbackSave(Long userId, String title, String message, Throwable t) {
        Notification notif = Notification.builder()
                .userId(userId)
                .title(title)
                .message("[FALLBACK] " + message)
                .channel("IN_APP")
                .readStatus(false)
                .createdAt(LocalDateTime.now()).build();
        notificationRepo.save(notif);
        logRepo.save(LogTrace.builder()
                .userId(userId)
                .notificationId(notif.getId())
                .action("FALLBACK")
                .details("Fallback saved due to: " + t.getMessage())
                .createdAt(LocalDateTime.now()).build());
        return notif;
    }
}
