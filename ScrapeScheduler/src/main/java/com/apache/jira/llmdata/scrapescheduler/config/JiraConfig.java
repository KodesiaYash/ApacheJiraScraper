package com.apache.jira.llmdata.scrapescheduler.config;

import io.r2dbc.spi.R2dbcException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration properties for JIRA API client and database operations.
 */
@Component
@ConfigurationProperties(prefix = "jira.api")
@Getter
@Setter
public class JiraConfig {
    /** Base URL of the JIRA instance */
    private String baseUrl;
    
    /** Number of results per page when fetching issues */
    private Integer pageSize = 100;
    
    /** List of project keys to process */
    private List<String> projectKeys = new ArrayList<>();
    
    // Retry Configuration
    
    /** Initial delay in milliseconds for retry attempts */
    private long retryDelay = 1000L;
    
    /** Maximum number of retry attempts */
    private int maxRetryAttempts = 3;
    
    /** Maximum backoff time in milliseconds between retries */
    private long maxBackoffMs = 30000L;
    
    /** Backoff multiplier for exponential backoff */
    private double backoffMultiplier = 2.0;
    
    /** Request timeout in seconds */
    private int requestTimeoutSeconds = 30;
    
    /** Whether to enable database retries */
    private boolean enableDbRetry = true;
    
    /**
     * Get the request timeout in milliseconds
     * @return request timeout in milliseconds
     */
    public long getRequestTimeoutMs() {
        return requestTimeoutSeconds * 1000L;
    }
    
    /**
     * Get the map of retryable exceptions with their retry counts
     * @return map of retryable exceptions
     */
    public Map<Class<? extends Throwable>, Boolean> getRetryableExceptions() {
        Map<Class<? extends Throwable>, Boolean> retryableExceptions = new HashMap<>();
        
        // Database related exceptions
        retryableExceptions.put(R2dbcException.class, true);
        retryableExceptions.put(TransientDataAccessException.class, true);
        retryableExceptions.put(TransientDataAccessResourceException.class, true);
        retryableExceptions.put(CannotCreateTransactionException.class, true);
        
        // Network related exceptions
        retryableExceptions.put(java.net.SocketTimeoutException.class, true);
        retryableExceptions.put(java.net.ConnectException.class, true);
        retryableExceptions.put(java.net.SocketException.class, true);
        
        // Other transient exceptions
        retryableExceptions.put(org.springframework.dao.QueryTimeoutException.class, true);
        retryableExceptions.put(org.springframework.dao.DeadlockLoserDataAccessException.class, true);
        
        return retryableExceptions;
    }
}
