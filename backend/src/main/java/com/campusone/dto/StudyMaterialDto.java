package com.campusone.dto;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudyMaterialDto {
    private Long id;
    private String title;
    private String description;
    private String departmentName;
    private Long departmentId;
    private Integer semester;
    private String subjectCode;
    private String subjectName;
    private Long subjectId;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String uploadedByName;
    private Instant createdAt;
    private boolean ownUpload;
}
