package com.campusone.entity;

import java.time.Instant;
import java.time.LocalDateTime;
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
@Document(collection = "events")
public class CampusEvent {
    @Id
    private Long id;

    private String title;
    private String description;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    @Indexed
    private LocalDateTime eventDate;

    private String venue;

    @Indexed
    private Long createdById;

    @DocumentReference(lazy = false)
    private User createdBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
        this.createdById = createdBy != null ? createdBy.getId() : null;
    }
}
