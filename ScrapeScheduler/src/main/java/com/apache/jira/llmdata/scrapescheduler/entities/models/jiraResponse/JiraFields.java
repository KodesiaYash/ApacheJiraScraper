package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraFields {
    private JiraStatus status;
    private JiraPriority priority;
    private JiraIssueType issuetype;
    private JiraUser assignee;
    private JiraUser reporter;
    private JiraUser creator;
    private JiraProject project;
    private String summary;
    private String description;
    private JiraResolution resolution;
    private String created;
    private String updated;
    private JiraVotes votes;
    private List<JiraVersion> fixVersions;
    private List<JiraComponent> components;
    private List<JiraIssueLink> issuelinks;
    
    @JsonProperty("customfield_12310420")
    private String timeTrackingOriginalEstimate;
    
    @JsonProperty("customfield_12310920")
    private String timeTrackingRemainingEstimate;
}
