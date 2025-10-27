package com.apache.jira.llmdata.scrapescheduler.control.job;

import com.apache.jira.llmdata.scrapescheduler.config.JiraConfig;
import com.apache.jira.llmdata.scrapescheduler.control.service.CheckpointService;
import com.apache.jira.llmdata.scrapescheduler.control.service.JiraScrapeService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
public class JiraScrapeJob implements Job {

    @Autowired
    private JiraScrapeService jiraScrapeService;

    @Autowired
    private CheckpointService checkpointService;

    // Maximum number of concurrent project processing
    private static final int CONCURRENCY_LEVEL = 3;
    
    @Autowired
    private JiraConfig jiraConfig;

    @Override
    public void execute(JobExecutionContext context) {
        List<String> projectKeys = jiraConfig.getProjectKeys();
        if (projectKeys == null || projectKeys.isEmpty()) {
            log.error("No project keys configured. Please check jira.api.project-keys in application.properties");
            return;
        }
        
        log.info("Starting JiraScrapeJob for projects: {}", projectKeys);
        
        // Process all projects with controlled concurrency
        Flux.fromIterable(projectKeys)
            .flatMap(this::processProject, CONCURRENCY_LEVEL)
            .doOnComplete(() -> log.info("JiraScrapeJob completed for all projects"))
            .subscribe(
                null, // onNext (not used for Void)
                error -> log.error("Error in JiraScrapeJob", error),
                () -> log.info("All projects processed successfully")
            );
    }
    
    /**
     * Process a single project: fetch data and update checkpoint
     * @param projectKey The project key to process
     * @return Mono that completes when the project is processed
     */
    private Mono<Void> processProject(String projectKey) {
        log.info("Starting processing for project: {}", projectKey);
        
        return jiraScrapeService.fetchAndPublishProjectData(projectKey)
            .then(Mono.defer(() -> {
                log.info("Updating checkpoint for project: {}", projectKey);
                return checkpointService.updateLastUpdatedForProject(projectKey, Instant.now())
                    .doOnSuccess(v -> log.info("Successfully updated checkpoint for project: {}", projectKey))
                    .doOnError(e -> log.error("Failed to update checkpoint for project {}: {}", 
                        projectKey, e.getMessage()));
            }))
            .doOnSuccess(v -> log.info("Successfully processed project: {}", projectKey))
            .doOnError(e -> log.error("Error processing project {}: {}", projectKey, e.getMessage(), e))
            .onErrorResume(e -> {
                log.error("Skipping project {} due to error: {}", projectKey, e.getMessage());
                return Mono.empty();
            });
    }
}
