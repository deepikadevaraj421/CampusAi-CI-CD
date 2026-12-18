package com.campusone.service;

import com.campusone.dto.OcrTimetableResult;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
public class TimetableOcrService {
    private final boolean geminiEnabled;
    private final String geminiApiKey;
    private final String geminiModel;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
    private final SubjectRepository subjectRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private static final Set<String> IMAGE_EXT = Set.of(".png", ".jpg", ".jpeg", ".webp", ".gif", ".bmp", ".pdf");
    private static final Map<String, String> MIME = Map.of(
            ".png", "image/png",
            ".jpg", "image/jpeg",
            ".jpeg", "image/jpeg",
            ".webp", "image/webp",
            ".gif", "image/gif",
            ".bmp", "image/bmp",
            ".pdf", "application/pdf"
    );

    public TimetableOcrService(
            @Value("${app.gemini.enabled:false}") boolean geminiEnabled,
            @Value("${app.gemini.api-key:}") String geminiApiKey,
            @Value("${app.gemini.model:gemini-2.0-flash}") String geminiModel,
            SubjectRepository subjectRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository) {
        this.geminiEnabled = geminiEnabled;
        this.geminiApiKey = geminiApiKey;
        this.geminiModel = geminiModel;
        this.subjectRepository = subjectRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
    }

    public OcrTimetableResult extract(MultipartFile file, Long departmentId) {
        if (!this.geminiEnabled || this.geminiApiKey == null || this.geminiApiKey.isBlank()) {
            throw ApiException.badRequest("OCR is not configured. Enable GEMINI_ENABLED and set GEMINI_API_KEY, or enter the timetable manually.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
        if (!IMAGE_EXT.contains(ext)) {
            throw ApiException.badRequest("Only image or PDF files are supported for OCR (png, jpg, jpeg, webp, pdf)");
        }
        if (file.getSize() > 8L * 1024L * 1024L) {
            throw ApiException.badRequest("Image too large (max 8 MB)");
        }
        Department dept = this.departmentRepository.findById(departmentId)
                .orElseThrow(() -> ApiException.notFound("Department not found"));
        String b64;
        try {
            b64 = Base64.getEncoder().encodeToString(file.getBytes());
        } catch (Exception e) {
            throw ApiException.badRequest("Could not read uploaded image");
        }
        String deptHint = dept.getCode() + " - " + dept.getName();
        String prompt = ("This is a photo/image of a college class timetable.\n"
                + "Extract every timetable cell as structured data for department \"%s\".\n"
                + "Return ONLY a JSON array (no markdown, no explanation). Each element:\n"
                + "{\n"
                + "  \"dayOfWeek\": \"MON\"|\"TUE\"|\"WED\"|\"THU\"|\"FRI\"|\"SAT\"|\"SUN\",\n"
                + "  \"period\": <integer period number or null>,\n"
                + "  \"startTime\": \"HH:mm\" (24h),\n"
                + "  \"endTime\": \"HH:mm\" (24h),\n"
                + "  \"subjectCode\": \"<subject code if visible, else null>\",\n"
                + "  \"subjectName\": \"<subject name if visible, else null>\",\n"
                + "  \"facultyName\": \"<teacher name if visible, else null>\",\n"
                + "  \"substituteName\": \"<substitute teacher if marked, else null>\",\n"
                + "  \"classroom\": \"<room if visible, else null>\",\n"
                + "  \"section\": \"<section like A/B if visible, else null>\",\n"
                + "  \"semester\": <integer if visible, else null>\n"
                + "}\nSkip empty cells and headers. If a value is unreadable use null.\n").formatted(deptHint);
        try {
            Map<String, String> inlineData = Map.of("mime_type", MIME.getOrDefault(ext, "image/png"), "data", b64);
            Map<String, Object> part = new HashMap<>();
            part.put("inline_data", inlineData);
            Map<String, Object> textPart = Map.of("text", prompt);
            Map<String, Object> content = Map.of("parts", List.of(textPart, part));
            Map<String, Object> bodyMap = new HashMap<>();
            bodyMap.put("contents", List.of(content));
            bodyMap.put("generationConfig", Map.of("responseMimeType", "application/json", "temperature", 0.1));
            String body = this.objectMapper.writeValueAsString(bodyMap);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + this.geminiModel + ":generateContent?key=" + this.geminiApiKey))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(60L))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = this.objectMapper.readTree(response.body());
            if (root.has("error")) {
                throw ApiException.badRequest("Gemini OCR error: " + root.path("error").path("message").asText("unknown"));
            }
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            text = text.replaceAll("^```(json)?|```$", "").trim();
            JsonNode arr = this.objectMapper.readTree(text);
            if (!arr.isArray()) {
                throw ApiException.badRequest("OCR did not return tabular data. Try a clearer image.");
            }
            OcrTimetableResult result = new OcrTimetableResult();
            result.setOcrEnabled(true);
            result.setEngine("gemini-vision");
            List<OcrTimetableResult.Row> rows = new ArrayList<>();
            int idx = 0;
            for (JsonNode n : arr) {
                rows.add(this.mapRow(n, idx++, dept));
            }
            result.setRows(rows);
            result.setWarning("OCR output may contain errors — review and correct each row before saving.");
            return result;
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Timetable OCR failed: {}", e.getMessage());
            throw ApiException.badRequest("OCR extraction failed: " + e.getMessage());
        }
    }

    private OcrTimetableResult.Row mapRow(JsonNode n, int idx, Department dept) {
        OcrTimetableResult.Row r = new OcrTimetableResult.Row();
        r.setRowIndex(idx);
        r.setDayOfWeek(this.normalizeDay(n.path("dayOfWeek").asText(null)));
        r.setPeriod(n.path("period").isNumber() ? n.path("period").asInt() : null);
        r.setStartTime(n.path("startTime").asText(null));
        r.setEndTime(n.path("endTime").asText(null));
        r.setSubjectCode(this.blankToNull(n.path("subjectCode").asText(null)));
        r.setSubjectName(this.blankToNull(n.path("subjectName").asText(null)));
        r.setFacultyName(this.blankToNull(n.path("facultyName").asText(null)));
        r.setSubstituteName(this.blankToNull(n.path("substituteName").asText(null)));
        r.setClassroom(this.blankToNull(n.path("classroom").asText(null)));
        r.setSection(this.blankToNull(n.path("section").asText(null)));
        r.setSemester(n.path("semester").isNumber() ? n.path("semester").asInt() : null);
        r.setRawText(n.toString());
        if (r.getSubjectCode() != null || r.getSubjectName() != null) {
            String code = r.getSubjectCode() != null ? r.getSubjectCode().toUpperCase(Locale.ROOT) : "";
            String sname = r.getSubjectName() != null ? r.getSubjectName().toLowerCase(Locale.ROOT) : "";
            Subject match = this.subjectRepository.findByDepartmentId(dept.getId()).stream()
                    .filter(s -> s.getCode().equalsIgnoreCase(code)
                            || (sname.length() > 2 && s.getName().toLowerCase(Locale.ROOT).contains(sname))
                            || (code.length() > 2 && s.getName().toLowerCase(Locale.ROOT).contains(code.toLowerCase(Locale.ROOT))))
                    .findFirst()
                    .orElse(null);
            if (match != null) {
                r.setSubjectId(match.getId());
                r.setSubjectCode(match.getCode());
                r.setSubjectName(match.getName());
            } else {
                r.setError("Subject not matched — select manually");
            }
        } else {
            r.setError("Subject missing — select manually");
        }
        if (r.getFacultyName() != null) {
            String fn = r.getFacultyName().toLowerCase(Locale.ROOT);
            User f = this.userRepository.findByRoleAndDepartmentIdOrderByName(Role.STAFF, dept.getId()).stream()
                    .filter(u -> u.getName().toLowerCase(Locale.ROOT).contains(fn) || fn.contains(u.getName().toLowerCase(Locale.ROOT)))
                    .findFirst()
                    .orElse(null);
            if (f != null) {
                r.setFacultyId(f.getId());
            }
        }
        if (r.getSubstituteName() != null) {
            String sn = r.getSubstituteName().toLowerCase(Locale.ROOT);
            User s2 = this.userRepository.findByRoleAndDepartmentIdOrderByName(Role.STAFF, dept.getId()).stream()
                    .filter(u -> u.getName().toLowerCase(Locale.ROOT).contains(sn) || sn.contains(u.getName().toLowerCase(Locale.ROOT)))
                    .findFirst()
                    .orElse(null);
            if (s2 != null) {
                r.setSubstituteFacultyId(s2.getId());
            }
        }
        return r;
    }

    private String normalizeDay(String d) {
        if (d == null) {
            return null;
        }
        String v = d.trim().toUpperCase(Locale.ROOT);
        return switch (v) {
            case "MONDAY" -> "MON";
            case "TUESDAY" -> "TUE";
            case "WEDNESDAY" -> "WED";
            case "THURSDAY" -> "THU";
            case "FRIDAY" -> "FRI";
            case "SATURDAY" -> "SAT";
            case "SUNDAY" -> "SUN";
            default -> v.length() >= 3 ? v.substring(0, 3) : null;
        };
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() || "null".equalsIgnoreCase(s.trim()) ? null : s.trim();
    }
}
