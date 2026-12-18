package com.campusone.dto;

import java.util.List;
import lombok.Data;

@Data
public class OcrTimetableResult {
    private boolean ocrEnabled;
    private String engine;
    private List<Row> rows;
    private String warning;

    @Data
    public static class Row {
        private int rowIndex;
        private String dayOfWeek;
        private Integer period;
        private String startTime;
        private String endTime;
        private String subjectCode;
        private String subjectName;
        private Long subjectId;
        private String facultyName;
        private Long facultyId;
        private String substituteName;
        private Long substituteFacultyId;
        private String classroom;
        private String section;
        private Integer semester;
        private String rawText;
        private String error;
    }
}
