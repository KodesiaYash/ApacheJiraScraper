package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class JiraProjectCategory {
    private String self;
    private String id;
    private String description;
    private String name;
}
