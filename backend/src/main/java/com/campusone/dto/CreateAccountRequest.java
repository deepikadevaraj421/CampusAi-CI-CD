package com.campusone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateAccountRequest {
    @NotBlank
    @Size(max = 150)
    private String name;

    @NotBlank
    @Pattern(regexp = "STUDENT|STAFF|HOD", message = "Role must be STUDENT, STAFF or HOD")
    private String role;

    @NotBlank
    private String departmentCode;

    private String initial;

    @Min(2000)
    @Max(2100)
    private Integer admissionYear;

    private Boolean sendEmail;
}
