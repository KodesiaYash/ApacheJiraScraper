package com.apache.jira.llmdata.datatransformworker.boundary.persistence;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface JiraIssueRepository extends ReactiveMongoRepository<JiraIssue, String> {
    Mono<JiraIssue> findByKey(String key);
    Mono<Boolean> existsByKey(String key);
}
