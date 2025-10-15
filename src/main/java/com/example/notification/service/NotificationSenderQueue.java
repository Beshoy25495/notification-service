package com.example.notification.service;

import com.example.notification.model.NotificationPayload;
import org.springframework.stereotype.Component;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class NotificationSenderQueue {
    private BlockingQueue<NotificationPayload> queue = new LinkedBlockingQueue<>();

    public void enqueue(NotificationPayload p) {
        queue.offer(p);
    }

    public NotificationPayload take() throws InterruptedException {
        return queue.take();
    }
}
