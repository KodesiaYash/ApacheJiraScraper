package com.apache.jira.llmdata.datatransformworker.boundary.client;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class JiraClient {

    @Qualifier("jiraWebClient")
    private final WebClient webClient;

    @Value("${jira.api.timeout-ms:5000}")
    private long timeoutMs;

    @Value("${jira.api.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${jira.api.retry.backoff-ms:1000}")
    private long retryBackoffMs;

    public Mono<JiraIssue> getIssue(String issueKey) {
        return webClient.get()
                .uri("/issue/{issueKey}", issueKey)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .onStatus(
                        status -> status == HttpStatus.TOO_MANY_REQUESTS,
                        response -> Mono.error(new RateLimitExceededException("Jira API rate limit exceeded"))
                )
                .bodyToMono(JiraIssue.class)
                .timeout(Duration.ofMillis(timeoutMs))
                .retryWhen(Retry.backoff(maxRetryAttempts, Duration.ofMillis(retryBackoffMs))
                        .filter(throwable -> {
                            if (throwable instanceof WebClientResponseException) {
                                WebClientResponseException ex = (WebClientResponseException) throwable;
                                return ex.getStatusCode().is5xxServerError() || 
                                       ex.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS;
                            }
                            return false;
                        })
                        .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> {
                            log.warn("Max retries ({}) reached for Jira issue {}", 
                                    maxRetryAttempts, issueKey);
                            return new JiraApiException("Max retries reached for Jira issue: " + issueKey);
                        }))
                .doOnError(WebClientResponseException.class, e -> 
                    log.error("Error fetching Jira issue {}: {}", issueKey, e.getResponseBodyAsString())
                )
                .onErrorResume(e -> {
                    log.error("Failed to fetch Jira issue {}: {}", issueKey, e.getMessage());
                    return Mono.error(new JiraApiException("Failed to fetch Jira issue: " + issueKey, e));
                });
    }

    public static class RateLimitExceededException extends JiraApiException {
        public RateLimitExceededException(String message) {
            super(message);
        }
    }

    public static class JiraApiException extends RuntimeException {
        public JiraApiException(String message) {
            super(message);
        }

        public JiraApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
