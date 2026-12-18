package com.campusone.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.Map;
import lombok.Data;

@Data
public class BatchAttendanceRequest {
    private Long subjectId;

    @NotNull
    private LocalDate date;

    @NotNull
    private String period;

    private Integer semester;
    private String academicYear;

    @NotNull
    private Map<Long, String> records;
}
