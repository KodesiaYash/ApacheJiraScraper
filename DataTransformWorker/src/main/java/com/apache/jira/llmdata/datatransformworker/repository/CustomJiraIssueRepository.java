package com.apache.jira.llmdata.datatransformworker.repository;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import reactor.core.publisher.Mono;

public interface CustomJiraIssueRepository {
    Mono<JiraIssue> upsertByKey(JiraIssue issue);
}
