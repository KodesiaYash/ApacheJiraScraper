package com.apache.jira.llmdata.scrapescheduler.boundary.repository;

import com.apache.jira.llmdata.scrapescheduler.entities.models.ProjectCheckpoint;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface ProjectCheckpointRepository extends ReactiveCrudRepository<ProjectCheckpoint, Long> {
    /**
     * Retrieves a ProjectCheckpoint by its project key.
     *
     * @param projectKey the project key
     * @return a Mono containing the ProjectCheckpoint if found, empty otherwise
     */
    @Query("SELECT * FROM processed_project_pages WHERE project_key = :projectKey")
    Mono<ProjectCheckpoint> findByProjectKey(String projectKey);
}
