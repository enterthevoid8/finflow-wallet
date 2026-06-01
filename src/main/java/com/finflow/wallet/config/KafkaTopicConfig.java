package com.finflow.wallet.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${finflow.kafka.transaction-topic}")
    private String transactionTopic;

    @Value("${finflow.kafka.partitions:3}")
    private int partitions;

    @Value("${finflow.kafka.replicas:1}")
    private short replicas;

    @Bean
    public NewTopic transactionTopic() {
        return TopicBuilder.name(transactionTopic)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}
