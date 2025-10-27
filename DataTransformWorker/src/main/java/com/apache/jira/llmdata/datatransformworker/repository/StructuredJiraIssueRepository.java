package com.apache.jira.llmdata.datatransformworker.repository;

import com.apache.jira.llmdata.datatransformworker.entity.model.StructuredJiraIssue;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface StructuredJiraIssueRepository extends ReactiveMongoRepository<StructuredJiraIssue, ObjectId> {
    Mono<StructuredJiraIssue> findByJiraKey(String jiraKey);
    Mono<Boolean> existsByJiraKey(String jiraKey);
    Mono<Void> deleteByJiraKey(String jiraKey);
}
