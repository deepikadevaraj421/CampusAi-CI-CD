package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "announcements")
public class Announcement {
    @Id
    private Long id;

    private String title;
    private String description;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    private Integer targetSemester;

    @Builder.Default
    private Priority priority = Priority.MEDIUM;

    private String attachmentPath;
    private String attachmentName;

    @Indexed
    private Long publishedById;

    @DocumentReference(lazy = false)
    private User publishedBy;

    @Indexed
    @Builder.Default
    private Instant publishedAt = Instant.now();

    @Builder.Default
    private Instant createdAt = Instant.now();

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }

    public void setPublishedBy(User publishedBy) {
        this.publishedBy = publishedBy;
        this.publishedById = publishedBy != null ? publishedBy.getId() : null;
    }

    public enum Priority {
        LOW,
        MEDIUM,
        HIGH
    }
}
