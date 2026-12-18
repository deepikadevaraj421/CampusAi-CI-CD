package com.campusone.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExcelPreviewResult {
    private int totalRows;
    private int validRows;
    private int invalidRows;
    private List<ExcelRowResult> rows;
}
