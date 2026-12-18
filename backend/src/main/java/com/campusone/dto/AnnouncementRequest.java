package com.campusone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AnnouncementRequest {
    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    private String description;

    private Long departmentId;
    private Integer targetSemester;

    @Pattern(regexp = "LOW|MEDIUM|HIGH")
    private String priority = "MEDIUM";

    private String attachmentPath;
    private String attachmentName;
}
