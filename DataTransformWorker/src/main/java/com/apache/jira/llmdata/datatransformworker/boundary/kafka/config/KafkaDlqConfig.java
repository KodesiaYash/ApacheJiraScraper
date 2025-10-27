package com.apache.jira.llmdata.datatransformworker.boundary.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.time.Duration;

@Configuration
public class KafkaDlqConfig {
    
    @Value("${app.kafka.dlq-topic:jira-issues-dlq}")
    private String dlqTopic;
    
    @Bean
    public NewTopic dlqTopic() {
        return TopicBuilder.name(dlqTopic)
                         .partitions(3)
                         .replicas(2)
                         .config(TopicConfig.RETENTION_MS_CONFIG, 
                               String.valueOf(Duration.ofDays(7).toMillis()))
                         .build();
    }
}
