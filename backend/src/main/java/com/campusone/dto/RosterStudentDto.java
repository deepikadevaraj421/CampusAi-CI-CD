package com.campusone.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RosterStudentDto {
    private Long studentId;
    private String name;
    private String email;
    private Integer admissionYear;
    private Integer semester;
}
