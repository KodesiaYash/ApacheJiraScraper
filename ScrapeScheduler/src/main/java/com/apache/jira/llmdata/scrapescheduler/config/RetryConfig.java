package com.apache.jira.llmdata.scrapescheduler.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.RetryPolicy;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

@Configuration
@EnableRetry
@RequiredArgsConstructor
public class RetryConfig {

    private final JiraConfig jiraConfig;

    @Bean
    public RetryTemplate retryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();
        
        // Configure retry policy
        RetryPolicy retryPolicy = new SimpleRetryPolicy(
            jiraConfig.getMaxRetryAttempts(),
            jiraConfig.getRetryableExceptions(),
            true);  // Traverse the exception cause chain
        
        // Configure backoff policy
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(jiraConfig.getRetryDelay());
        backOffPolicy.setMultiplier(jiraConfig.getBackoffMultiplier());
        backOffPolicy.setMaxInterval(jiraConfig.getMaxBackoffMs());
        
        retryTemplate.setRetryPolicy(retryPolicy);
        retryTemplate.setBackOffPolicy(backOffPolicy);
        
        return retryTemplate;
    }
}
