package com.campusone.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentRowDto {
    private Long id;
    private String name;
    private String email;
    private String departmentName;
    private Integer admissionYear;
    private Integer semester;
    private Double attendancePercentage;
    private Double averageMarks;
    private long arrearCount;
    private String primaryDomain;
    private boolean resumeAvailable;
}
