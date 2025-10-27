package com.apache.jira.llmdata.datatransformworker.repository;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.config.EnableReactiveMongoRepositories;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
@EnableReactiveMongoRepositories
public interface JiraIssueRepository extends ReactiveMongoRepository<JiraIssue, String>, CustomJiraIssueRepository {
    
    @Query("{ 'key': ?0 }")
    Mono<JiraIssue> findByKey(String key);
    
    @Query(value = "{ 'key': ?0 }", exists = true)
    Mono<Boolean> existsByKey(String key);
    
    @Query(value = "{ 'fields.project.key': ?0, 'key': { $regex: ?1 } }", exists = true)
    Mono<Boolean> existsByProjectKeyAndIssueId(String projectKey, String issueIdPattern);
}
