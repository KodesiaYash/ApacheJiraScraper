package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraIssueLink {
    private String id;
    private String self;
    private JiraIssueType type;
    private JiraIssueOutward outwardIssue;
    private JiraIssueInward inwardIssue;
}
