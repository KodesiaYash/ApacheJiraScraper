package com.apache.jira.llmdata.scrapescheduler.boundary.httpClient;

import com.apache.jira.llmdata.scrapescheduler.config.JiraConfig;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ApacheJiraRequest;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ApacheJiraResponse;
import com.apache.jira.llmdata.scrapescheduler.exception.JiraApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.TimeoutException;


@Slf4j
@Component
public class ApacheJiraClient {

    private final JiraConfig jiraConfig;
    private final Duration requestTimeout;

    private final WebClient webClient;

    public ApacheJiraClient(final JiraConfig jiraConfig) {
        this.jiraConfig = jiraConfig;
        this.requestTimeout = Duration.ofSeconds(jiraConfig.getRequestTimeoutSeconds());
        final String baseUrl = jiraConfig.getBaseUrl().endsWith("/")
                ? jiraConfig.getBaseUrl()
                : jiraConfig.getBaseUrl() + "/";

        this.webClient = WebClient.builder()
                .baseUrl(baseUrl + "rest/api/3")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .filter((request, next) -> next.exchange(request)
                        .timeout(requestTimeout)
                        .onErrorResume(TimeoutException.class, e -> {
                            log.warn("Request to JIRA API timed out after {} seconds", requestTimeout.getSeconds());
                            return Mono.error(new JiraApiException("Request to JIRA API timed out", e));
                        }))
                .build();
    }

    /**
     * Fetch issues from a JIRA project reactively with retry mechanism
     * @param request The request containing project and pagination details
     * @return Mono containing the JIRA API response or empty Mono if all retries fail
     */
    @Retryable(
        value = { JiraApiException.class },
        maxAttemptsExpression = "#{@jiraConfig.getMaxRetryAttempts()}",
        backoff = @Backoff(
            delayExpression = "#{@jiraConfig.getRetryDelay()}",
            multiplierExpression = "#{@jiraConfig.getBackoffMultiplier()}",
            maxDelayExpression = "#{@jiraConfig.getMaxBackoffMs()}"
        )
    )
    public Mono<ApacheJiraResponse> fetchProjectIssues(final ApacheJiraRequest request) {
        final int attempt = RetrySynchronizationManager.getContext().getRetryCount() + 1;
        log.debug("Attempt {} to fetch JIRA issues for project {}", attempt, request.getProjectKey());

        String jql = String.format("project=%s AND updated >= \"%s\" ORDER BY updated ASC",
                request.getProjectKey(),
                request.getLastUpdatedAt());

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .queryParam("jql", jql)
                        .queryParam("startAt", request.getStartAt())
                        .queryParam("maxResults", request.getMaxResults())
                        .queryParam("fields", String.join(",", request.getFields()))
                        .queryParam("expand", "changelog,comments")
                        .build())
                .retrieve()
                .onStatus(
                    status -> status.is4xxClientError() || status.is5xxServerError(),
                    response -> response.bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .flatMap(errorBody -> {
                            log.error("JIRA API error: {} - {}", response.statusCode(), errorBody);
                            return handleErrorResponse(response.statusCode(), request);
                        })
                )
                .bodyToMono(ApacheJiraResponse.class)
                .doOnSuccess(response -> log.debug("Successfully fetched {} issues", response.getIssues().size()))
                .onErrorResume(e -> {
                    log.error("Error fetching JIRA issues (attempt {}/{}): {}", 
                            attempt, jiraConfig.getMaxRetryAttempts(), e.getMessage());
                    return Mono.error(new JiraApiException("Failed to fetch JIRA issues: " + e.getMessage(), e));
                });
    }

    /**
     * Recovery method when all retry attempts are exhausted
     */
    @Recover
    public Mono<ApacheJiraResponse> recoverFetchProjectIssues(JiraApiException e, ApacheJiraRequest request) {
        log.warn("All {} retry attempts failed for project {}. Skipping this batch. Error: {}", 
                jiraConfig.getMaxRetryAttempts(), request.getProjectKey(), e.getMessage());
        return Mono.empty();
    }

    /**
     * Handle error responses from JIRA API
     */
    private Mono<? extends Throwable> handleErrorResponse(HttpStatusCode status, ApacheJiraRequest request) {
        String errorMessage = String.format("JIRA API returned %d for project %s", 
                status.value(), request.getProjectKey());
        
        if (status == HttpStatus.TOO_MANY_REQUESTS) {
            log.warn("Rate limit exceeded for project {}", request.getProjectKey());
            // This will trigger the retry mechanism with backoff
            return Mono.error(new JiraApiException("Rate limit exceeded - will retry", status));
        } else if (status.is4xxClientError()) {
            if (status == HttpStatus.UNAUTHORIZED) {
                log.error("Authentication failed for JIRA API");
                return Mono.error(new JiraApiException("Authentication failed", status));
            } else if (status == HttpStatus.FORBIDDEN) {
                log.error("Insufficient permissions to access JIRA API");
                return Mono.error(new JiraApiException("Insufficient permissions", status));
            } else if (status == HttpStatus.NOT_FOUND) {
                log.error("JIRA project not found: {}", request.getProjectKey());
                return Mono.error(new JiraApiException("Project not found", status));
            }
            log.warn("Client error: {} - {}", status, errorMessage);
        } else if (status.is5xxServerError()) {
            log.warn("JIRA server error ({}): {}", status, errorMessage);
            // Retry on server errors
            return Mono.error(new JiraApiException("Server error - will retry", status));
        }
        
        return Mono.error(new JiraApiException(errorMessage, status));
    }
}
