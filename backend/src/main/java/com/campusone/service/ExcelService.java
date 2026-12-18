package com.campusone.service;

import com.campusone.dto.CreateAccountRequest;
import com.campusone.dto.ExcelPreviewResult;
import com.campusone.dto.ExcelRowResult;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.exception.ApiException;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.UserRepository;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ExcelService {
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final EmailGenerationService emailGenerationService;

    public ExcelPreviewResult parseAndValidate(MultipartFile file) {
        List<CreateAccountRequest> parsed = new ArrayList<>();
        List<ExcelRowResult> results = new ArrayList<>();
        Set<String> emailsInFile = new HashSet<>();
        try (InputStream in = file.getInputStream();
             Workbook wb = file.getOriginalFilename() != null && file.getOriginalFilename().toLowerCase().endsWith(".xls")
                     ? new HSSFWorkbook(in)
                     : new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            Row header = sheet.getRow(0);
            if (header == null) {
                return ExcelPreviewResult.builder()
                        .totalRows(0)
                        .validRows(0)
                        .invalidRows(0)
                        .rows(List.of())
                        .build();
            }
            Map<String, Integer> colIndex = new HashMap<>();
            for (Cell cell : header) {
                colIndex.put(this.normalizeHeader(this.cellToString(cell)), cell.getColumnIndex());
            }
            for (int i = 1; i <= sheet.getLastRowNum(); ++i) {
                Row row = sheet.getRow(i);
                if (row == null || this.isBlankRow(row)) {
                    continue;
                }
                int rowNum = i + 1;
                String name = this.cellStr(row, colIndex, "name", "studentname", "fullname", "student");
                String role = this.cellStr(row, colIndex, "role");
                String dept = this.cellStr(row, colIndex, "department", "dept", "departmentcode", "deptcode", "departmentname", "deptname");
                String yearStr = this.cellStr(row, colIndex, "admissionyear", "year", "batch", "batchyear", "joiningyear", "admissionyr");
                String initial = this.cellStr(row, colIndex, "initial", "initials");
                List<String> errors = new ArrayList<>();
                if (role == null || role.isBlank()) {
                    role = "STUDENT";
                }
                Role parsedRole = null;
                try {
                    parsedRole = Role.valueOf(role.trim().toUpperCase());
                    if (parsedRole == Role.ADMIN) {
                        errors.add("ADMIN role is not allowed");
                    }
                } catch (IllegalArgumentException e2) {
                    errors.add("Invalid role: " + role);
                }
                if (name == null || name.isBlank()) {
                    errors.add("Name is required");
                }
                if (dept == null || dept.isBlank()) {
                    errors.add("Department is required");
                }
                Integer year = null;
                if (yearStr != null && !yearStr.isBlank()) {
                    try {
                        year = Integer.parseInt(yearStr.trim());
                    } catch (NumberFormatException e3) {
                        errors.add("Admission year must be a number");
                    }
                }
                if (parsedRole == Role.STUDENT && year == null && errors.stream().noneMatch(e -> e.contains("Admission year"))) {
                    errors.add("Admission year is required for students");
                }
                Department deptEntity = dept == null ? null : this.resolveDepartment(dept);
                if (dept != null && !dept.isBlank() && deptEntity == null) {
                    errors.add("Unknown department: " + dept);
                } else if (deptEntity != null && !deptEntity.isActive()) {
                    errors.add("Department '" + deptEntity.getName() + "' is inactive");
                }
                String generatedEmail = null;
                if (errors.isEmpty() && deptEntity != null) {
                    try {
                        generatedEmail = this.emailGenerationService.generate(name, parsedRole, deptEntity, initial, year);
                        if (!emailsInFile.add(generatedEmail.toLowerCase(Locale.ROOT))) {
                            errors.add("Duplicate row in file: " + generatedEmail);
                        } else if (this.userRepository.existsByEmail(generatedEmail)) {
                            errors.add("Account already exists: " + generatedEmail);
                        }
                    } catch (Exception e4) {
                        errors.add(e4.getMessage());
                    }
                }
                CreateAccountRequest req = new CreateAccountRequest();
                req.setName(name);
                req.setRole(role);
                req.setDepartmentCode(deptEntity != null ? deptEntity.getCode() : dept);
                req.setAdmissionYear(year);
                req.setInitial(initial);
                parsed.add(req);
                results.add(ExcelRowResult.builder()
                        .rowNumber(rowNum)
                        .valid(errors.isEmpty())
                        .name(name)
                        .role(role)
                        .departmentCode(deptEntity != null ? deptEntity.getCode() : dept)
                        .admissionYear(year)
                        .initial(initial)
                        .generatedEmail(generatedEmail)
                        .errors(errors)
                        .build());
            }
        } catch (Exception e5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read Excel file: " + e5.getMessage());
        }
        long valid = results.stream().filter(ExcelRowResult::isValid).count();
        return ExcelPreviewResult.builder()
                .totalRows(results.size())
                .validRows((int) valid)
                .invalidRows(results.size() - (int) valid)
                .rows(results)
                .build();
    }

    private Department resolveDepartment(String input) {
        String v = input.trim();
        return this.departmentRepository.findByCodeIgnoreCase(v)
                .or(() -> this.departmentRepository.findAll().stream()
                        .filter(d -> d.getName().equalsIgnoreCase(v)
                                || d.getName().toLowerCase(Locale.ROOT).contains(v.toLowerCase(Locale.ROOT))
                                || v.toLowerCase(Locale.ROOT).contains(d.getCode().toLowerCase(Locale.ROOT)))
                        .findFirst())
                .orElse(null);
    }

    private String cellStr(Row row, Map<String, Integer> cols, String... names) {
        for (String n : names) {
            Integer idx = cols.get(n);
            if (idx == null) {
                continue;
            }
            Cell cell = row.getCell(idx);
            if (cell == null) {
                continue;
            }
            String v = this.cellToString(cell);
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }

    private String cellToString(Cell cell) {
        if (cell == null) {
            return "";
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                double d = cell.getNumericCellValue();
                if (d == Math.floor(d)) {
                    yield String.valueOf((long) d);
                }
                yield String.valueOf(d);
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }

    private boolean isBlankRow(Row row) {
        for (Cell c : row) {
            String v = this.cellToString(c);
            if (v != null && !v.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String normalizeHeader(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
