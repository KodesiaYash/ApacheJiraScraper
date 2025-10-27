package com.apache.jira.llmdata.datatransformworker.control.processor;

import com.apache.jira.llmdata.datatransformworker.client.JiraClient;
import com.apache.jira.llmdata.datatransformworker.control.service.IssueEnrichmentService;
import com.apache.jira.llmdata.datatransformworker.entity.JiraIssue;
import com.apache.jira.llmdata.datatransformworker.repository.JiraIssueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Service responsible for processing Jira issues.
 * Handles the business logic for processing and persisting Jira issues.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JiraIssueProcessor {

    private final JiraClient jiraClient;
    private final JiraIssueRepository jiraIssueRepository;
    private final IssueEnrichmentService enrichmentService;

    @Transactional
    public Mono<Void> processIssue(JiraIssue issue) {
        return Mono.just(issue)
            .doOnNext(i -> log.info("Processing Jira issue: {}", i.getKey()))
            .flatMap(this::processIssueIfNotExists)
            .then();
    }
    
    private Mono<JiraIssue> processIssueIfNotExists(JiraIssue issue) {
        return jiraIssueRepository.existsByKey(issue.getKey())
            .flatMap(exists -> exists ? 
                handleExistingIssue(issue) : 
                processNewIssue(issue));
    }
    
    private Mono<JiraIssue> handleExistingIssue(JiraIssue issue) {
        log.info("Skipping already processed issue: {}", issue.getKey());
        return Mono.empty();
    }
    
    private Mono<JiraIssue> processNewIssue(JiraIssue issue) {
        return enrichmentService.enrichWithMetadata(issue)
            .map(this::prepareForSaving)
            .flatMap(jiraIssueRepository::save)
            .doOnSuccess(saved -> 
                log.debug("Successfully saved issue: {}", saved.getKey()))
            .doOnError(error -> 
                log.error("Error saving issue {}: {}", issue.getKey(), error.getMessage()));
    }
    
    private JiraIssue prepareForSaving(JiraIssue issue) {
        issue.setProcessedAt(Instant.now());
        issue.setProcessedSuccessfully(true);
        return issue;
    }
}
