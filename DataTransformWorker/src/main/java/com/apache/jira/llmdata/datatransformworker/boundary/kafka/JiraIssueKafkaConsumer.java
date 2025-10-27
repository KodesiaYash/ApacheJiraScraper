package com.apache.jira.llmdata.datatransformworker.boundary.kafka;

import com.apache.jira.llmdata.datatransformworker.boundary.kafka.model.ErrorWrapper;
import com.apache.jira.llmdata.datatransformworker.control.service.IssueEnrichmentService;
import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import org.springframework.dao.DuplicateKeyException;
import com.apache.jira.llmdata.datatransformworker.exception.ProcessingException;
import com.apache.jira.llmdata.datatransformworker.repository.JiraIssueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.kafka.core.reactive.ReactiveKafkaProducerTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.function.Function;

@Slf4j
@Component
@RequiredArgsConstructor
public class JiraIssueKafkaConsumer {

    private final JiraIssueRepository jiraIssueRepository;
    private final IssueEnrichmentService enrichmentService;
    private final ReactiveKafkaProducerTemplate<String, ErrorWrapper> dlqProducer;
    
    @Value("${app.kafka.dlq-topic:jira-issues-dlq}")
    private String dlqTopic;

    @Bean
    public Function<Flux<Message<JiraIssue>>, Mono<Void>> processJiraIssues() {
        return flux -> flux
            .flatMap(message -> {
                ConsumerRecord<String, JiraIssue> record = 
                    (ConsumerRecord<String, JiraIssue>) message.getHeaders()
                        .get(KafkaHeaders.RAW_DATA, ConsumerRecord.class);
                
                return processRecord(record)
                    .doOnSuccess(issue -> acknowledge(message))
                    .onErrorResume(e -> handleError(record, e, message));
            });
    }

    private Mono<JiraIssue> processRecord(ConsumerRecord<String, JiraIssue> record) {
        JiraIssue issue = record.value();
        log.info("Processing Jira issue: {} (Partition: {}, Offset: {})", 
            issue.getKey(), record.partition(), record.offset());

        return enrichmentService.enrichWithMetadata(issue)
            .flatMap(jiraIssueRepository::upsertByKey)
            .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                .filter(ex -> ex instanceof OptimisticLockingFailureException || 
                            ex instanceof DuplicateKeyException)
                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> 
                    new ProcessingException("Failed to process after " + 
                        retrySignal.totalRetries() + " attempts")));
    }

    /**
     * Handle an error when processing a Jira issue.
     *
     * If the error is retryable (i.e. an {@link OptimisticLockingFailureException} or a
     * {@link DuplicateKeyException}), the method will send the error to the DLQ topic and
     * acknowledge the message. If the sending to the DLQ topic fails, the method will log an
     * error message and return an empty {@link Mono}.
     *
     * @param record The consumer record containing the Jira issue that failed to process.
     * @param error The error that occurred when processing the Jira issue.
     * @param message The message containing the Jira issue that failed to process.
     * @return a {@link Mono} that completes when the error has been handled.
     */
    private Mono<Void> handleError(ConsumerRecord<String, JiraIssue> record,
                                   Throwable error,
                                   Message<?> message) {
        log.error("Error processing message: {}", record.key(), error);
        return sendToDlq(record, error)
            .doOnSuccess(v -> acknowledge(message))
            .onErrorResume(e -> {
                log.error("Failed to send to DLQ: {}", record.key(), e);
                return Mono.empty();
            });
    }

    private Mono<Void> sendToDlq(ConsumerRecord<String, JiraIssue> record, Throwable error) {
        ErrorWrapper errorWrapper = ErrorWrapper.from(record, error);
        return dlqProducer.send(dlqTopic, record.key(), errorWrapper)
            .doOnSuccess(result -> 
                log.info("Successfully sent to DLQ: {}", record.key()))
            .doOnError(e -> 
                log.error("Failed to send to DLQ: {}", record.key(), e))
            .then();
    }

    private void acknowledge(Message<?> message) {
        Acknowledgment ack = message.getHeaders()
            .get(KafkaHeaders.ACKNOWLEDGMENT, Acknowledgment.class);
        if (ack != null) {
            ack.acknowledge();
        }
    }
}
