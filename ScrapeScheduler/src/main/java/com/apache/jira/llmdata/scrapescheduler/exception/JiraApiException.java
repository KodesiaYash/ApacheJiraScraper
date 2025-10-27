package com.apache.jira.llmdata.scrapescheduler.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/**
 * Custom exception for JIRA API related errors
 */
public class JiraApiException extends RuntimeException {
    private final HttpStatusCode statusCode;

    public JiraApiException(String message) {
        super(message);
        this.statusCode = null;
    }

    public JiraApiException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = null;
    }

    public JiraApiException(String message, HttpStatusCode statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public JiraApiException(String message, Throwable cause, HttpStatus statusCode) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public boolean isRetryable() {
        // Consider 5xx errors and rate limiting as retryable
        return statusCode == null || 
               statusCode.is5xxServerError() || 
               statusCode == HttpStatus.TOO_MANY_REQUESTS ||
               statusCode == HttpStatus.REQUEST_TIMEOUT;
    }
}
