package com.campusone.entity;

import java.math.BigDecimal;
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
@Document(collection = "internal_marks")
@CompoundIndex(name = "internal_mark_unique_idx", def = "{'studentId': 1, 'subjectId': 1, 'semester': 1, 'assessment': 1}", unique = true)
public class InternalMark {
    @Id
    private Long id;

    @Indexed
    private Long studentId;

    @DocumentReference(lazy = false)
    private User student;

    @Indexed
    private Long subjectId;

    @DocumentReference(lazy = false)
    private Subject subject;

    private Integer semester;
    private String assessment;
    private BigDecimal marks;

    @Builder.Default
    private BigDecimal maxMarks = new BigDecimal("50");

    @Indexed
    private Long updatedById;

    @DocumentReference(lazy = false)
    private User updatedBy;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public void setStudent(User student) {
        this.student = student;
        this.studentId = student != null ? student.getId() : null;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
        this.subjectId = subject != null ? subject.getId() : null;
    }

    public void setUpdatedBy(User updatedBy) {
        this.updatedBy = updatedBy;
        this.updatedById = updatedBy != null ? updatedBy.getId() : null;
    }
}
