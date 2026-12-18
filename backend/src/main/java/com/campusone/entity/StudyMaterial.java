package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "study_materials")
@CompoundIndex(name = "mat_dept_sem_idx", def = "{'departmentId': 1, 'semester': 1, 'active': 1}")
public class StudyMaterial {
    @Id
    private Long id;

    private String title;
    private String description;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    private Integer semester;

    @Indexed
    private Long subjectId;

    @DocumentReference(lazy = false)
    private Subject subject;

    private String filePath;
    private String fileName;
    private Long fileSize;
    private String fileType;

    @Indexed
    private Long uploadedById;

    @DocumentReference(lazy = false)
    private User uploadedBy;

    @Builder.Default
    private boolean active = true;

    @Builder.Default
    private Instant createdAt = Instant.now();

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
        this.subjectId = subject != null ? subject.getId() : null;
    }

    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
        this.uploadedById = uploadedBy != null ? uploadedBy.getId() : null;
    }
}
