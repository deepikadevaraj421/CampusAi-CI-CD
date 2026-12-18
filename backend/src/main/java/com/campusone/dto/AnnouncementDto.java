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
public class AnnouncementDto {
    private Long id;
    private String title;
    private String description;
    private String departmentName;
    private Long departmentId;
    private Integer targetSemester;
    private String priority;
    private String attachmentName;
    private String publishedByName;
    private Long publishedById;
    private String publishedByRole;
    private Instant publishedAt;
}
