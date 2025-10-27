package com.apache.jira.llmdata.scrapescheduler.control.service;

import com.apache.jira.llmdata.scrapescheduler.boundary.httpClient.ApacheJiraClient;
import com.apache.jira.llmdata.scrapescheduler.boundary.persistenceClient.KafkaPublisher;
import com.apache.jira.llmdata.scrapescheduler.config.JiraConfig;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ApacheJiraRequest;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ApacheJiraResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class JiraScrapeService {

    private final ApacheJiraClient jiraClient;
    private final CheckpointService checkpointService;
    private final JiraConfig jiraConfig;
    private final KafkaPublisher kafkaPublisher;


    /**
     * Fetch and publish all issues for a project.
     * Issues are published to Kafka as soon as they're received.
     * 
     * @param projectKey The project key to fetch issues for
     * @return Mono that completes when all pages have been processed
     */
    public Mono<Void> fetchAndPublishProjectData(final String projectKey) {
        return checkpointService.getLastUpdatedForProject(projectKey)
            .flatMap(lastUpdated -> {
                // Store lastUpdated in a final variable to use in the expand operation
                final Instant lastUpdatedFinal = lastUpdated;
                
                return Mono.defer(() -> fetchPage(projectKey, lastUpdatedFinal, 0))
                    .expand(response -> {
                        // Publish all issues from the current page
                        response.getIssues().forEach(issue -> {
                            log.debug("Publishing issue: {}", issue.getKey());
                            kafkaPublisher.publishIssue(issue);
                        });
                        
                        // Check if we need to fetch the next page
                        int nextStartAt = response.getStartAt() + response.getMaxResults();
                        if (nextStartAt < response.getTotal()) {
                            return fetchPage(projectKey, lastUpdatedFinal, nextStartAt);
                        }
                        return Mono.empty();
                    })
                    .then()
                    .doOnSuccess(v -> log.info("Completed publishing all issues for project: {}", projectKey))
                    .doOnError(e -> log.error("Error processing project {}: {}", projectKey, e.getMessage(), e));
            });
    }

    private Mono<ApacheJiraResponse> fetchPage(final String projectKey, final Instant lastUpdated, final int startAt) {
        final ApacheJiraRequest request = ApacheJiraRequest.builder()
                .projectKey(projectKey)
                .startAt(startAt)
                .maxResults(jiraConfig.getPageSize())
                .lastUpdatedAt(lastUpdated)
                .build();

        return jiraClient.fetchProjectIssues(request);
    }
}
