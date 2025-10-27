package com.apache.jira.llmdata.scrapescheduler.entities.models.jiraResponse;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class JiraAvatarUrls {
    @JsonProperty("48x48")
    private String size48;
    @JsonProperty("24x24")
    private String size24;
    @JsonProperty("16x16")
    private String size16;
    @JsonProperty("32x32")
    private String size32;
}
