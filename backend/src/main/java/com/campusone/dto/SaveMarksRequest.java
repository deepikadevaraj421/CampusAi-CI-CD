package com.campusone.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

@Data
public class SaveMarksRequest {
    @NotNull
    private Long subjectId;

    @NotNull
    private Integer semester;

    private String type;
    private String assessment;
    private List<Entry> entries;

    @Data
    public static class Entry {
        private Long studentId;
        private BigDecimal marks;
        private BigDecimal maxMarks;
    }
}
