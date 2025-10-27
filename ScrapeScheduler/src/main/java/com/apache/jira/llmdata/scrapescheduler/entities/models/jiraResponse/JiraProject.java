package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraProject {
    private String self;
    private String id;
    private String key;
    private String name;
    private String projectTypeKey;
    private JiraProjectCategory projectCategory;
    private JiraAvatarUrls avatarUrls;
}
