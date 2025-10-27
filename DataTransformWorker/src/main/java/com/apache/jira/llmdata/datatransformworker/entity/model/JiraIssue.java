package com.apache.jira.llmdata.datatransformworker.entity.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "jira_issues")
@CompoundIndex(def = "{'key': 1, 'fields.project.key': 1}", unique = true, name = "idx_key_project_key")
public class JiraIssue {
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String key;
    
    @Version
    private Long version;
    private String self;
    private JiraFields fields;
    private Map<String, Object> metadata;
    private Instant processedAt;
    private boolean processedSuccessfully;
    private String errorMessage;
    private int retryCount;
}

@Data
class JiraFields {
    private String summary;
    private String description;
    private JiraStatus status;
    private JiraUser assignee;
    private JiraUser reporter;
    private JiraIssueType issuetype;
    private JiraPriority priority;
    private List<String> labels;
    private Instant created;
    private Instant updated;
    private Instant resolutiondate;
    private JiraProject project;
    
    @JsonProperty("customfield_12312320")
    private Object storyPoints;
    
    // Add other custom fields as needed
}

@Data
class JiraStatus {
    private String name;
    private String description;
    private JiraStatusCategory statusCategory;
}

@Data
class JiraStatusCategory {
    private String name;
    private String key;
    private String colorName;
}

@Data
class JiraUser {
    private String name;
    private String displayName;
    private String emailAddress;
    private Map<String, String> avatarUrls;
}

@Data
class JiraIssueType {
    private String name;
    private String description;
    private boolean subtask;
}

@Data
class JiraPriority {
    private String name;
    private String description;
    private String iconUrl;
}

@Data
class JiraProject {
    private String id;
    private String key;
    private String name;
    private String projectTypeKey;
    private Map<String, String> avatarUrls;
}
