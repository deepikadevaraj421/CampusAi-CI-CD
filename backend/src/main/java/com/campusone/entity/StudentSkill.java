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
@Document(collection = "student_skills")
@CompoundIndex(name = "student_skill_unique_idx", def = "{'studentId': 1, 'skill': 1}", unique = true)
public class StudentSkill {
    @Id
    private Long id;

    @Indexed
    private Long studentId;

    @DocumentReference(lazy = false)
    private User student;

    private String skill;

    public void setStudent(User student) {
        this.student = student;
        this.studentId = student != null ? student.getId() : null;
    }
}
