package com.campusone.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryDto {
    private Integer semester;
    private String academicYear;
    private String subjectCode;
    private String subjectName;
    private long totalDays;
    private long presentDays;
    private long absentDays;
    private double percentage;
}
