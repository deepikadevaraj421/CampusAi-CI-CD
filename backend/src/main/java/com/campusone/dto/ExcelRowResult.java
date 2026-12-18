package com.campusone.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExcelRowResult {
    private int rowNumber;
    private boolean valid;
    private String name;
    private String role;
    private String departmentCode;
    private Integer admissionYear;
    private String initial;
    private String generatedEmail;
    private List<String> errors;
}
