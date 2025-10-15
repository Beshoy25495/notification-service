package com.example.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "news-partition-exchange";
    public static final int NUM_PARTITIONS = 4;
    public static final int MAX_RETRY_ATTEMPTS = 3;

    @Bean
    public TopicExchange newsExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean(name = "partitionQueueNames")
    public String[] partitionQueueNames() {
        String[] arr = new String[NUM_PARTITIONS];
        for (int i = 0; i < NUM_PARTITIONS; i++) {
            arr[i] = "news.partition." + i;
        }
        return arr;
    }

    @Bean
    public List<Queue> partitionQueues() {
        List<Queue> queues = new ArrayList<>();
        for (int i = 0; i < NUM_PARTITIONS; i++) {
            String dlq = "news.partition." + i + ".dlq";
            String qName = "news.partition." + i;
            Map<String, Object> args = new java.util.HashMap<String, Object>();
            args.put("x-dead-letter-exchange", "");
            args.put("x-dead-letter-routing-key", dlq);
            args.put("x-message-ttl", 120000);
            queues.add(new Queue(qName, true, false, false, args));
            queues.add(new Queue(dlq, true));
        }
        return queues;
    }

    @Bean
    public List<Binding> bindings(TopicExchange newsExchange) {
        List<Binding> bindings = new ArrayList<>();
        for (int i = 0; i < NUM_PARTITIONS; i++) {
            String qName = "news.partition." + i;
            bindings.add(BindingBuilder.bind(new Queue(qName)).to(newsExchange).with(qName));
        }
        return bindings;
    }
}
