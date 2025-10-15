package com.example.notification.service;

import com.example.notification.model.NotificationPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

@Component
public class NotificationWorker implements InitializingBean, Runnable {

    private static final Logger log = LoggerFactory.getLogger(NotificationWorker.class);
    private final NotificationSenderQueue queue;
    private final PushSender pushSender;

    public NotificationWorker(NotificationSenderQueue queue, PushSender pushSender) {
        this.queue = queue;
        this.pushSender = pushSender;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        Thread t = new Thread(this, "notification-worker");
        t.start();
    }

    @Override
    public void run() {
        while (true) {
            try {
                NotificationPayload p = queue.take();
                MDC.put("userId", String.valueOf(p.getUserId()));
                MDC.put("notificationId", p.getNotificationId() == null ? "null" : String.valueOf(p.getNotificationId()));
                pushSender.send(p.getUserId(), p.getTitle(), p.getMessage());
                MDC.clear();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ex) {
                log.error("Worker error", ex);
            }
        }
    }
}
