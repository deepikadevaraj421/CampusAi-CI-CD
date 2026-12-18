package com.campusone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DepartmentRequest {
    @NotBlank
    @Size(max = 20)
    @Pattern(regexp = "^[A-Za-z0-9]+$", message = "Code must be alphanumeric")
    private String code;

    @NotBlank
    @Size(max = 100)
    private String name;

    private Boolean active;
}
