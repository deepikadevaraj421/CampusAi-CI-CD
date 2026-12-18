package com.campusone.entity;

import java.time.Instant;
import java.time.LocalDate;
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
@Document(collection = "attendance")
@CompoundIndex(name = "att_session_unique_idx", def = "{'studentId': 1, 'subjectId': 1, 'sessionDate': 1, 'period': 1}", unique = true)
public class Attendance {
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

    @Indexed
    private LocalDate sessionDate;

    private Integer semester;
    private String academicYear;
    private String period;
    private Status status;

    @Indexed
    private Long markedById;

    @DocumentReference(lazy = false)
    private User markedBy;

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

    public void setMarkedBy(User markedBy) {
        this.markedBy = markedBy;
        this.markedById = markedBy != null ? markedBy.getId() : null;
    }

    public enum Status {
        PRESENT,
        ABSENT,
        LATE,
        ON_DUTY,
        LEAVE
    }
}
