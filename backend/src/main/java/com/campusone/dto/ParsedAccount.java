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
public class ParsedAccount {
    private String name;
    private String role;
    private String departmentCode;
    private String departmentName;
    private Integer admissionYear;
    private String initial;
    private String generatedEmail;
    private boolean valid;
    private List<String> missingFields;
    private List<String> warnings;
}
