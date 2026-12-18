package com.campusone.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClassAssignmentRequest {
    @NotNull
    private Long departmentId;

    @NotNull
    private Integer semester;

    @Size(max = 10)
    private String section;
}
