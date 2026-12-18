package com.campusone.dto;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InternalMarkDto {
    private String assessment;
    private BigDecimal marks;
    private BigDecimal maxMarks;
}
