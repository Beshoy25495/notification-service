package com.example.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PushSender {
    private static final Logger log = LoggerFactory.getLogger(PushSender.class);

    public void send(Long userId, String title, String message) {
        log.info("📲 Sending push to user {} -> {} : {}", userId, title, message);
    }
}
