package com.apache.jira.llmdata.scrapescheduler.boundary.persistenceClient;

import com.apache.jira.llmdata.scrapescheduler.config.KafkaConfig;
import com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse.JiraIssue;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.kafka.sender.KafkaSender;
import reactor.kafka.sender.SenderRecord;

@Slf4j

@Service
@AllArgsConstructor
public class KafkaPublisher {

    private final KafkaSender<String, String> kafkaSender;
    private final KafkaConfig kafkaConfig;

    private final ObjectMapper objectMapper = new ObjectMapper();


    /**
     * Publish a single JiraIssue to Kafka
     *
     * @param issue The JiraIssue to publish
     */
    public void publishIssue(JiraIssue issue) {
        try {
            kafkaSender.send(
                    Mono.just(SenderRecord.create(
                            kafkaConfig.getTopicIssues(),
                            null,
                            null,
                            issue.getKey(),
                            objectMapper.writeValueAsString(issue),
                            issue.getKey()
                    ))
            ).doOnError(error ->
                    log.error("Error sending issue {} to Kafka: {}", issue.getKey(), error.getMessage(), error)
            ).subscribe(result ->
                    log.trace("Successfully sent issue to Kafka: {}", result.correlationMetadata())
            );
        } catch (JsonProcessingException e) {
            log.error("Error serializing JiraIssue to JSON: {}", issue.getKey(), e);
        }
    }
}
