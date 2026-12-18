package com.campusone.dto;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubjectMarksDto {
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer semester;
    private List<InternalMarkDto> internals;
    private BigDecimal internalTotal;
    private BigDecimal internalMax;
    private BigDecimal internalPercentage;
    private SemesterExamDto semesterExam;
    private boolean hasArrear;
    private String status;
}
