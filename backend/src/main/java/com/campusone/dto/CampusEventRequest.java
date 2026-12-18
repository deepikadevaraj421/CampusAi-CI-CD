package com.campusone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class CampusEventRequest {
    @NotBlank
    @Size(max = 200)
    private String title;

    private String description;
    private Long departmentId;

    @NotNull
    private LocalDateTime eventDate;

    @Size(max = 200)
    private String venue;
}
