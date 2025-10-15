package com.example.notification.service;

import com.example.notification.config.RabbitMQConfig;
import com.example.notification.model.NewsMessage;
import com.example.notification.entity.LogTrace;
import com.example.notification.repository.LogTraceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.api.ChannelAwareMessageListener;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DynamicNewsListenerRegistrar implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(DynamicNewsListenerRegistrar.class);

    private final ConnectionFactory connectionFactory;
    private final LogTraceRepository logRepo;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    public DynamicNewsListenerRegistrar(ConnectionFactory connectionFactory,
                                        LogTraceRepository logRepo,
                                        RabbitTemplate rabbitTemplate) {
        this.connectionFactory = connectionFactory;
        this.logRepo = logRepo;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        for (int i = 0; i < RabbitMQConfig.NUM_PARTITIONS; i++) {
            String queueName = "news.partition." + i;
            SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(connectionFactory);
            container.setQueueNames(queueName);

            container.setMessageListener((ChannelAwareMessageListener) (message, channel) -> {
                try {
                    byte[] body = message.getBody();
                    NewsMessage msg = mapper.readValue(body, NewsMessage.class);

                    MDC.put("categoryId", String.valueOf(msg.getCategoryId()));
                    process(queueName, msg);
                    MDC.clear();

                    // ACK the message on success
                    if (channel != null) {
                        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
                    } else {
                        log.error("Channel is null, message not acknowledged, please check the channel");
                    }
                } catch (Exception ex) {
                    log.error("Error in listener for queue {}", queueName, ex);

                    // attempt retry logic: check x-attempts header if exists
                    Integer attempts = (Integer) message.getMessageProperties().getHeaders()
                            .getOrDefault("x-attempts", 0);
                    attempts++;

                    if (attempts >= RabbitMQConfig.MAX_RETRY_ATTEMPTS) {
                        // publish to DLQ
                        String dlqName = queueName + ".dlq";
                        rabbitTemplate.convertAndSend("", dlqName, message.getBody());
                        log.warn("Message sent to DLQ={} after {} attempts", dlqName, attempts);

                        logRepo.save(LogTrace.builder()
                                .userId(null)
                                .notificationId(null)
                                .action("SENT_TO_DLQ")
                                .details("Exceeded attempts=" + attempts)
                                .createdAt(LocalDateTime.now()).build());

                    } else {
                        // publish to retry queue with TTL for backoff (e.g., attempts * 5000 ms)
                        String retryQueue = queueName + ".retry";
                        long delay = attempts * 5000L;

                        MessageProperties newProps = new MessageProperties();
                        newProps.getHeaders().put("x-attempts", attempts);
                        newProps.setExpiration(String.valueOf(delay));

                        Message newMsg = new Message(message.getBody(), newProps);
                        rabbitTemplate.send("", retryQueue, newMsg);

                        log.info("Requeued to retry queue={} with attempts={} delay={}ms", retryQueue, attempts, delay);

                        logRepo.save(LogTrace.builder()
                                .userId(null)
                                .notificationId(null)
                                .action("REQUEUED")
                                .details("Requeued to retry queue attempts=" + attempts)
                                .createdAt(LocalDateTime.now()).build());
                    }

                    // ACK original message so it doesn't get re-delivered immediately
                    channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
                }
            });

            container.setConcurrentConsumers(1); // one consumer per partition (ordered)
            container.start();
            log.info("Started dynamic listener for queue={}", queueName);
        }
    }

    private void process(String queueName, NewsMessage msg) {
        log.info("Processing partition={}, category={}, title={}", queueName, msg.getCategoryId(), msg.getTitle());
        logRepo.save(LogTrace.builder()
                .userId(null)
                .notificationId(null)
                .action("CONSUMED")
                .details("Consumed from " + queueName + " title=" + msg.getTitle())
                .createdAt(LocalDateTime.now()).build());
        try {
            Thread.sleep(150); // simulate processing, will be removed in production and use any service provider e.x Firebase
        } catch (InterruptedException ignored) {
        }
    }
}
