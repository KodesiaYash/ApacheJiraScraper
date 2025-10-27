package com.apache.jira.llmdata.scrapescheduler.entities.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.time.Instant;

@Data
@Table("processed_project_pages")
public class ProjectCheckpoint {

    @Id
    private Long id;

    @Column("project_key")
    private String projectKey;

    @Column("last_updated")
    private Instant lastUpdated;

    // For R2DBC, we need to handle ID generation manually
    @Transient
    public boolean isNew() {
        return this.id == null;
    }
}
