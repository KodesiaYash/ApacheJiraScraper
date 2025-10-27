package com.apache.jira.llmdata.scrapescheduler.control.service;

import com.apache.jira.llmdata.scrapescheduler.config.JiraConfig;
import com.apache.jira.llmdata.scrapescheduler.boundary.repository.ProjectCheckpointRepository;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ProjectCheckpoint;
import com.apache.jira.llmdata.scrapescheduler.exception.DatabaseOperationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CheckpointService {

    private final ProjectCheckpointRepository checkpointRepository;
    private final JiraConfig jiraConfig;

    /**
     * Get the last updated timestamp for a project key
     *
     * @param projectKey the key of the project
     * @return Mono containing the Instant of last update, or default value if not present
     */
    /**
     * Get the last updated timestamp for a project key with retry logic
     * @param projectKey the key of the project
     * @return Mono containing the Instant of last update, or default value if not present
     */
    @Retryable(
        value = { Exception.class },
        maxAttemptsExpression = "${jira.api.max-retry-attempts:3}",
        backoff = @Backoff(
            delayExpression = "${jira.api.retry-delay:1000}",
            multiplierExpression = "${jira.api.backoff-multiplier:2.0}",
            maxDelayExpression = "${jira.api.max-backoff-ms:30000}"
        )
    )
    public Mono<Instant> getLastUpdatedForProject(final String projectKey) {
        if (log.isDebugEnabled()) {
            int attempt = RetrySynchronizationManager.getContext() != null ? 
                RetrySynchronizationManager.getContext().getRetryCount() + 1 : 1;
            log.debug("Attempt {}/{} to get last updated for project {}", 
                attempt, jiraConfig.getMaxRetryAttempts(), projectKey);
        }
        
        return checkpointRepository.findByProjectKey(projectKey)
                .map(ProjectCheckpoint::getLastUpdated)
                .defaultIfEmpty(LocalDateTime.of(2010, 1, 1, 0, 0).toInstant(ZoneOffset.UTC))
                .onErrorResume(e -> {
                    log.error("Error getting last updated for project {}: {}", projectKey, e.getMessage());
                    return Mono.error(new DatabaseOperationException("Failed to get last updated timestamp", e));
                });
    }
    
    /**
     * Recovery method when all retry attempts for getLastUpdatedForProject are exhausted
     */
    @Recover
    public Mono<Instant> recoverGetLastUpdatedForProject(Exception e, String projectKey) {
        log.warn("All {} retry attempts failed for getLastUpdatedForProject({}). Returning default timestamp. Error: {}", 
                jiraConfig.getMaxRetryAttempts(), projectKey, e.getMessage());
        return Mono.just(LocalDateTime.of(2010, 1, 1, 0, 0).toInstant(ZoneOffset.UTC));
    }

    /**
     * Update or create the checkpoint for a project.
     * @param projectKey the project key
     * @param lastUpdatedAt the timestamp to set as last updated
     * @return Mono<Void> that completes when the operation is done
     */
    /**
     * Update or create the checkpoint for a project with retry logic
     * @param projectKey the project key
     * @param lastUpdatedAt the timestamp to set as last updated
     * @return Mono<Void> that completes when the operation is done
     */
    @Retryable(
        value = { Exception.class },
        maxAttemptsExpression = "${jira.api.max-retry-attempts:3}",
        backoff = @Backoff(
            delayExpression = "${jira.api.retry-delay:1000}",
            multiplierExpression = "${jira.api.backoff-multiplier:2.0}",
            maxDelayExpression = "${jira.api.max-backoff-ms:30000}"
        )
    )
    @Transactional
    public Mono<Void> updateLastUpdatedForProject(final String projectKey, final Instant lastUpdatedAt) {
        if (log.isDebugEnabled()) {
            int attempt = RetrySynchronizationManager.getContext() != null ? 
                RetrySynchronizationManager.getContext().getRetryCount() + 1 : 1;
            log.debug("Attempt {}/{} to update last updated for project {} to {}", 
                attempt, jiraConfig.getMaxRetryAttempts(), projectKey, lastUpdatedAt);
        }
        
        return checkpointRepository.findByProjectKey(projectKey)
                .switchIfEmpty(Mono.defer(() -> {
                    ProjectCheckpoint newCheckpoint = new ProjectCheckpoint();
                    newCheckpoint.setProjectKey(projectKey);
                    return Mono.just(newCheckpoint);
                }))
                .flatMap(checkpoint -> {
                    checkpoint.setLastUpdated(lastUpdatedAt);
                    return checkpointRepository.save(checkpoint);
                })
                .then()
                .onErrorResume(e -> {
                    log.error("Error updating last updated for project {}: {}", projectKey, e.getMessage());
                    return Mono.error(new DatabaseOperationException("Failed to update last updated timestamp", e));
                });
    }
    
    /**
     * Recovery method when all retry attempts for updateLastUpdatedForProject are exhausted
     */
    @Recover
    public Mono<Void> recoverUpdateLastUpdatedForProject(Exception e, String projectKey, Instant lastUpdatedAt) {
        log.error("All {} retry attempts failed for updateLastUpdatedForProject({}, {}). Error: {}", 
                jiraConfig.getMaxRetryAttempts(), projectKey, lastUpdatedAt, e.getMessage());
        return Mono.error(new DatabaseOperationException("All retry attempts failed for update operation", e));
    }
}
