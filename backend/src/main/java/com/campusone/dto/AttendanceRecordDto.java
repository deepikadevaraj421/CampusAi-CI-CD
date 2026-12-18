package com.campusone.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecordDto {
    private Long id;
    private LocalDate date;
    private String day;
    private String subjectCode;
    private String subjectName;
    private String period;
    private String status;
    private Integer semester;
    private String academicYear;
}
