package com.apache.jira.llmdata.datatransformworker.repository;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class CustomJiraIssueRepositoryImpl implements CustomJiraIssueRepository {

    private final ReactiveMongoTemplate mongoTemplate;
    private static final int MAX_RETRIES = 3;
    private static final long BACKOFF_DELAY = 1000L; // 1 second

    @Override
    @Retryable(value = {Exception.class}, 
              maxAttempts = MAX_RETRIES, 
              backoff = @Backoff(delay = BACKOFF_DELAY))
    public Mono<JiraIssue> upsertByKey(JiraIssue issue) {
        Query query = new Query(Criteria.where("key").is(issue.getKey()));
        
        // First try to update existing document
        Update update = new Update()
            .set("self", issue.getSelf())
            .set("fields", issue.getFields())
            .set("updatedAt", java.time.Instant.now())
            .inc("version", 1);
            
        // Add all fields that should be updated
        if (issue.getMetadata() != null) {
            update.set("metadata", issue.getMetadata());
        }
        if (issue.getProcessedAt() != null) {
            update.set("processedAt", issue.getProcessedAt());
        }
        update.set("processedSuccessfully", issue.isProcessedSuccessfully());
        
        // First try to update existing document
        return mongoTemplate.updateFirst(
                query,
                update,
                JiraIssue.class
            )
            .flatMap(updateResult -> {
                if (updateResult.getMatchedCount() > 0) {
                    // Document was updated, fetch and return the updated document
                    return mongoTemplate.findOne(query, JiraIssue.class);
                } else {
                    // No document found, insert new one
                    return mongoTemplate.insert(issue);
                }
            });
    }
}
