package com.apache.jira.llmdata.scrapescheduler;

import com.apache.jira.llmdata.scrapescheduler.boundary.repository.ProjectCheckpointRepository;
import com.apache.jira.llmdata.scrapescheduler.control.service.CheckpointService;
import com.apache.jira.llmdata.scrapescheduler.entities.models.ProjectCheckpoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class ScrapeSchedulerApplicationTests {

    @Mock
    private ProjectCheckpointRepository checkpointRepository;

    private CheckpointService checkpointService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        checkpointService = new CheckpointService(checkpointRepository);
    }

    @Test
    void getLastUpdatedForProject_WhenNoCheckpointExists_ReturnsDefaultInstant() {
        // Given
        when(checkpointRepository.findByProjectKey(anyString()))
            .thenReturn(Mono.empty());

        // Expected default date from CheckpointService
        Instant expectedDefault = LocalDateTime.of(2010, 1, 1, 0, 0).toInstant(ZoneOffset.UTC);

        // When
        Mono<Instant> result = checkpointService.getLastUpdatedForProject("TEST");

        // Then
        StepVerifier.create(result)
            .expectNext(expectedDefault)
            .verifyComplete();
    }

    @Test
    void getLastUpdatedForProject_WhenCheckpointExists_ReturnsCheckpointTime() {
        // Given
        Instant expectedTime = LocalDateTime.of(2023, 1, 1, 0, 0).toInstant(ZoneOffset.UTC);
        ProjectCheckpoint checkpoint = new ProjectCheckpoint();
        checkpoint.setProjectKey("TEST");
        checkpoint.setLastUpdated(expectedTime);
        
        when(checkpointRepository.findByProjectKey(anyString()))
            .thenReturn(Mono.just(checkpoint));

        // When
        Mono<Instant> result = checkpointService.getLastUpdatedForProject("TEST");

        // Then
        StepVerifier.create(result)
            .expectNext(expectedTime)
            .verifyComplete();
    }
}
