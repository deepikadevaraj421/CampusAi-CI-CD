package com.campusone.entity;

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
@Document(collection = "staff_subject_assignments")
@CompoundIndex(name = "staff_subj_sem_unique_idx", def = "{'staffId': 1, 'subjectId': 1, 'semester': 1}", unique = true)
public class StaffSubjectAssignment {
    @Id
    private Long id;

    @Indexed
    private Long staffId;

    @DocumentReference(lazy = false)
    private User staff;

    @Indexed
    private Long subjectId;

    @DocumentReference(lazy = false)
    private Subject subject;

    private Integer semester;
    private String section;

    public void setStaff(User staff) {
        this.staff = staff;
        this.staffId = staff != null ? staff.getId() : null;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
        this.subjectId = subject != null ? subject.getId() : null;
    }
}
