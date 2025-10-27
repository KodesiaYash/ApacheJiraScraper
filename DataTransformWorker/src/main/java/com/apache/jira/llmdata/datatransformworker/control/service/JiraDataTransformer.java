package com.apache.jira.llmdata.datatransformworker.control.service;

import com.apache.jira.llmdata.datatransformworker.entity.model.JiraFields;
import com.apache.jira.llmdata.datatransformworker.entity.model.JiraIssue;
import com.apache.jira.llmdata.datatransformworker.entity.model.JiraUser;
import com.apache.jira.llmdata.datatransformworker.entity.model.StructuredJiraIssue;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class JiraDataTransformer {

    private static final String PROCESSOR_VERSION = "1.0.0";

    public Mono<StructuredJiraIssue> transform(JiraIssue rawIssue) {
{{ ... }}
            log.warn("Error extracting {}: {}", fieldName, e.getMessage());
        }
        return null;
    }
    
    private List<StructuredJiraIssue.Comment> extractComments(JiraFields fields) {
        // Since JiraFields doesn't have a comments field, return empty list for now
        // If you need to handle comments, you'll need to add a comments field to JiraFields
        return Collections.emptyList();
    }
    
    private Map<String, Object> extractCustomFields(JiraFields fields) {
        if (fields == null) {
            return Collections.emptyMap();
        }
        
        Map<String, Object> customFields = new HashMap<>();
        
        // Add story points if present
        if (fields.getStoryPoints() != null) {
            customFields.put("storyPoints", fields.getStoryPoints());
        }
        
        // Add any other custom fields here as needed
        // For example, if you add more custom fields to JiraFields, you can add them here
        
        return customFields;
    }
    
    private Instant parseInstant(String dateStr) {
        try {
            return dateStr != null ? Instant.parse(dateStr) : null;
        } catch (Exception e) {
            log.warn("Failed to parse date: {}", dateStr);
            return null;
        }
    }
    
    @SuppressWarnings("unchecked")
    private String safeGetString(Map<String, Object> map, String path) {
        try {
            String[] parts = path.split("\\.");
            Object current = map;
            for (String part : parts) {
                if (current instanceof Map) {
                    current = ((Map<String, Object>) current).get(part);
                    if (current == null) return null;
                } else {
                    return null;
                }
            }
            return current != null ? current.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }
    
    private static final List<String> STANDARD_FIELDS = List.of(
        "issuetype", "status", "priority", "summary", "description",
        "created", "updated", "reporter", "assignee", "comment"
    );
}
