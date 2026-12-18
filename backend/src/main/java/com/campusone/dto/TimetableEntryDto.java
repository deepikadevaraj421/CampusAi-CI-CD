package com.campusone.dto;

import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimetableEntryDto {
    private Long id;
    private String dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String subjectCode;
    private String subjectName;
    private Long subjectId;
    private Long facultyId;
    private String facultyName;
    private Long substituteFacultyId;
    private String substituteFacultyName;
    private Integer period;
    private String classroom;
    private Integer semester;
    private String section;
    private Long departmentId;
}
