package com.campusone.entity;

import java.time.LocalTime;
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
@Document(collection = "timetable_entries")
@CompoundIndex(name = "tt_dept_sem_day_idx", def = "{'departmentId': 1, 'semester': 1, 'dayOfWeek': 1}")
public class TimetableEntry {
    @Id
    private Long id;

    @Indexed
    private Long departmentId;

    @DocumentReference(lazy = false)
    private Department department;

    private Integer semester;
    private String section;
    private String dayOfWeek;
    private Integer period;
    private LocalTime startTime;
    private LocalTime endTime;

    @Indexed
    private Long subjectId;

    @DocumentReference(lazy = false)
    private Subject subject;

    @Indexed
    private Long facultyId;

    @DocumentReference(lazy = false)
    private User faculty;

    @Indexed
    private Long substituteFacultyId;

    @DocumentReference(lazy = false)
    private User substituteFaculty;

    private String classroom;

    public void setDepartment(Department department) {
        this.department = department;
        this.departmentId = department != null ? department.getId() : null;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
        this.subjectId = subject != null ? subject.getId() : null;
    }

    public void setFaculty(User faculty) {
        this.faculty = faculty;
        this.facultyId = faculty != null ? faculty.getId() : null;
    }

    public void setSubstituteFaculty(User substituteFaculty) {
        this.substituteFaculty = substituteFaculty;
        this.substituteFacultyId = substituteFaculty != null ? substituteFaculty.getId() : null;
    }
}
