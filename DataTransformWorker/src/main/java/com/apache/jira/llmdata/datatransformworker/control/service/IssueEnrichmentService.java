package com.apache.jira.llmdata.datatransformworker.control.service;

import com.apache.jira.llmdata.datatransformworker.boundary.client.JiraClient;
import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class IssueEnrichmentService {

    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final Duration INITIAL_BACKOFF = Duration.ofSeconds(5);
    
    private final JiraClient jiraClient;

    public Mono<JiraIssue> enrichWithMetadata(JiraIssue issue) {
        log.info("Enriching Jira issue: {}", issue.getKey());
        
        return Mono.just(createIssueCopy(issue))
            .flatMap(this::fetchAndEnrichIssue)
            .doOnError(error -> log.error("Error enriching issue {}: {}", issue.getKey(), error.getMessage()));
    }
    
    private JiraIssue createIssueCopy(JiraIssue issue) {
        JiraIssue copy = new JiraIssue();
        copy.setId(issue.getId());
        copy.setKey(issue.getKey());
        copy.setSelf(issue.getSelf());
        copy.setFields(issue.getFields());
        return copy;
    }
    
    private Mono<JiraIssue> fetchAndEnrichIssue(JiraIssue issue) {
        return fetchIssueWithRetry(issue.getKey())
            .map(fullIssue -> {
                issue.setMetadata(Map.of("full_issue", fullIssue));
                return issue;
            })
            .onErrorResume(error -> {
                log.warn("Could not enrich issue {}: {}", issue.getKey(), error.getMessage());
                return Mono.just(issue); // Return the original issue if enrichment fails
            });
    }
    
    private Mono<JiraIssue> fetchIssueWithRetry(String issueKey) {
        return jiraClient.getIssue(issueKey)
            .retryWhen(Retry.backoff(MAX_RETRY_ATTEMPTS, INITIAL_BACKOFF)
                .filter(throwable -> throwable instanceof JiraClient.RateLimitExceededException)
                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> 
                    new RuntimeException("Failed to fetch issue after " + MAX_RETRY_ATTEMPTS + " attempts"))
            );
    }
}
