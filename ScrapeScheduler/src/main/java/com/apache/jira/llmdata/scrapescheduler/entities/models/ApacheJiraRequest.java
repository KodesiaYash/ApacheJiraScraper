package com.apache.jira.llmdata.scrapescheduler.entities.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class ApacheJiraRequest {

    private final String projectKey;
    private final int startAt;
    private final int maxResults;
    private final List<String> fields;
    private final Instant lastUpdatedAt;

}
