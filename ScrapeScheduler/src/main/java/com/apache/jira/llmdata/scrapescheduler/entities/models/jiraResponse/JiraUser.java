package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraUser {
    private String self;
    private String name;
    private String key;
    private String displayName;
    private boolean active;
    private String timeZone;
    private JiraAvatarUrls avatarUrls;
}
