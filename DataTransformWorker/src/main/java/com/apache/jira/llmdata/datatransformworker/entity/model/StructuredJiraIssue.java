package com.apache.jira.llmdata.datatransformworker.entity.model;

import lombok.Data;
import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Document(collection = "structured_jira_issues")
public class StructuredJiraIssue {
    
    @Id
    private ObjectId id;
    private String jiraKey;
    private String projectKey;
    private String issueType;
    private String status;
    private String priority;
    private String summary;
    private String description;
    private Reporter reporter;
    private Assignee assignee;
    private Instant created;
    private Instant updated;
    private List<Comment> comments;
    private List<DerivedTask> derivedTasks;
    private Map<String, Object> customFields;
    private Metadata metadata;

    @Data
    public static class Reporter {
        private String id;
        private String displayName;
        private String email;
    }

    @Data
    public static class Assignee {
        private String id;
        private String displayName;
        private String email;
    }

    @Data
    public static class Comment {
        private String id;
        private String author;
        private String body;
        private Instant created;
        private Instant updated;
    }

    @Data
    public static class DerivedTask {
        private String type; // e.g., "SUMMARY", "CLASSIFICATION", "QNA"
        private String content;
        private String model; // e.g., "gpt-4", "claude-3-opus"
        private Instant processedAt;
        private Map<String, Object> metadata;
    }

    @Data
    public static class Metadata {
        private Instant processedAt;
        private String processorVersion;
        private Map<String, Object> enrichmentData;
    }
}
