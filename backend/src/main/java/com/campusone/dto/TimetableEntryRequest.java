package com.campusone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import lombok.Data;

@Data
public class TimetableEntryRequest {
    @NotNull
    private Long departmentId;

    @NotNull
    private Integer semester;

    @Size(max = 10)
    private String section;

    @NotBlank
    @Pattern(regexp = "MON|TUE|WED|THU|FRI|SAT|SUN")
    private String dayOfWeek;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    @NotNull
    private Long subjectId;

    private Long facultyId;
    private Long substituteFacultyId;
    private Integer period;

    @Size(max = 50)
    private String classroom;
}
