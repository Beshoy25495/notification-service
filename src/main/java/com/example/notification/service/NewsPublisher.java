package com.example.notification.service;

import com.example.notification.config.RabbitMQConfig;
import com.example.notification.model.NewsMessage;
import com.example.notification.repository.LogTraceRepository;
import com.example.notification.entity.LogTrace;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NewsPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final LogTraceRepository logRepo;

    public NewsPublisher(RabbitTemplate rabbitTemplate, LogTraceRepository logRepo) {
        this.rabbitTemplate = rabbitTemplate;
        this.logRepo = logRepo;
    }

    public void publish(NewsMessage message) {
        int partition = getPartition(message.getCategoryId());
        String routingKey = "news.partition." + partition;
        message.setPublishedAt(LocalDateTime.now());
        MDC.put("categoryId", String.valueOf(message.getCategoryId()));
        logRepo.save(LogTrace.builder()
                .userId(null)
                .notificationId(null)
                .action("PUBLISHED")
                .details("Published to " + routingKey + " title=" + message.getTitle())
                .createdAt(LocalDateTime.now()).build());
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, routingKey, message);
        MDC.clear();
    }

    private int getPartition(Long categoryId) {
        if (categoryId == null) return 0;
        return (int)(categoryId % RabbitMQConfig.NUM_PARTITIONS);
    }
}
