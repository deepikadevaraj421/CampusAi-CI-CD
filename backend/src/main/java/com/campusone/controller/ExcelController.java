package com.campusone.controller;

import com.campusone.dto.BulkCreateRequest;
import com.campusone.dto.ExcelPreviewResult;
import com.campusone.service.AccountService;
import com.campusone.service.ExcelService;
import java.io.ByteArrayOutputStream;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ExcelController {
    private final ExcelService excelService;
    private final AccountService accountService;

    @PostMapping("/upload-excel")
    public ResponseEntity<ExcelPreviewResult> uploadExcel(@RequestParam("file") MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (!name.endsWith(".xlsx") && !name.endsWith(".xls")) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(this.excelService.parseAndValidate(file));
    }

    @PostMapping("/bulk-from-excel")
    public ResponseEntity<?> bulkFromExcel(
            @RequestBody BulkCreateRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.accountService.createBulk(request.getAccounts(), admin.getUsername(), "EXCEL"));
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> template() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Accounts");
            Row header = sheet.createRow(0);
            String[] cols = new String[]{"Name", "Department", "Year"};
            for (int i = 0; i < cols.length; ++i) {
                header.createCell(i).setCellValue(cols[i]);
            }
            Row example = sheet.createRow(1);
            example.createCell(0).setCellValue("V. Vikkaram");
            example.createCell(1).setCellValue("AIML");
            example.createCell(2).setCellValue(2024.0);
            Row example2 = sheet.createRow(2);
            example2.createCell(0).setCellValue("R. Arun");
            example2.createCell(1).setCellValue("CSE");
            example2.createCell(2).setCellValue(2024.0);
            wb.write(out);
            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=account_template.xlsx")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(out.toByteArray());
        }
    }
}
