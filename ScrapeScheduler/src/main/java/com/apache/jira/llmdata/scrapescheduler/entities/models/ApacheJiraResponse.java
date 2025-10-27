package com.apache.jira.llmdata.scrapescheduler.entities.models;

import com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApacheJiraResponse {
    private String expand;
    private int startAt;
    private int maxResults;
    private int total;
    private List<JiraIssue> issues;
}
