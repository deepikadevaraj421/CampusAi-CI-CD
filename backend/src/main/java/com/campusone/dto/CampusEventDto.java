package com.campusone.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CampusEventDto {
    private Long id;
    private String title;
    private String description;
    private String departmentName;
    private LocalDateTime eventDate;
    private String venue;
    private Instant createdAt;
}
