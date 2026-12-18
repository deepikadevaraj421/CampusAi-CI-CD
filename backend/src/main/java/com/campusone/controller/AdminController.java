package com.campusone.controller;

import com.campusone.dto.AnnouncementDto;
import com.campusone.dto.AssistantResponse;
import com.campusone.dto.CredentialViewResponse;
import com.campusone.dto.DashboardStats;
import com.campusone.dto.DepartmentDto;
import com.campusone.dto.DepartmentRequest;
import com.campusone.dto.UserDto;
import com.campusone.entity.AccountCreationHistory;
import com.campusone.entity.AccountStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.exception.ApiException;
import com.campusone.repository.AccountCreationHistoryRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.UserRepository;
import com.campusone.service.ActivityLogService;
import com.campusone.service.AdminAnalyticsService;
import com.campusone.service.CollegeReportService;
import com.campusone.service.ContentService;
import com.campusone.service.CurrentUserService;
import com.campusone.service.DashboardService;
import com.campusone.service.DepartmentService;
import com.campusone.service.FileStorageService;
import com.campusone.service.UserService;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {
    private final DashboardService dashboardService;
    private final UserService userService;
    private final DepartmentService departmentService;
    private final ActivityLogService activityLogService;
    private final AccountCreationHistoryRepository historyRepository;
    private final AdminAnalyticsService adminAnalyticsService;
    private final FileStorageService fileStorageService;
    private final CollegeReportService collegeReportService;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ContentService contentService;
    private final CurrentUserService currentUserService;

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardStats> dashboard() {
        return ResponseEntity.ok(this.dashboardService.getStats());
    }

    @GetMapping("/report/college")
    public ResponseEntity<Map<String, Object>> collegeReport(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Integer admissionYear,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) Integer semester) {
        return ResponseEntity.ok(this.collegeReportService.report(departmentId, admissionYear, academicYear, semester));
    }

    @PostMapping("/assistant")
    public ResponseEntity<AssistantResponse> assistant(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(this.adminAnalyticsService.ask(body.get("question")));
    }

    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementDto>> announcements() {
        return ResponseEntity.ok(this.contentService.allAnnouncements());
    }

    @DeleteMapping("/announcements/{id}")
    public ResponseEntity<Void> deleteAnnouncement(@PathVariable Long id) {
        this.contentService.deleteAnnouncement(this.currentUserService.current(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public ResponseEntity<Page<UserDto>> users(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Role r = null;
        try {
            if (role != null && !role.isBlank()) {
                r = Role.valueOf(role.toUpperCase());
            }
        } catch (IllegalArgumentException ignored) {
        }
        AccountStatus s = null;
        try {
            if (status != null && !status.isBlank()) {
                s = AccountStatus.valueOf(status.toUpperCase());
            }
        } catch (IllegalArgumentException ignored) {
        }
        return ResponseEntity.ok(this.userService.search(
                r, search, departmentId, s,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @GetMapping("/students")
    public ResponseEntity<Page<UserDto>> students(@RequestParam Map<String, String> params) {
        return this.users(
                "STUDENT",
                params.get("search"),
                params.get("departmentId") != null ? Long.parseLong(params.get("departmentId")) : null,
                params.get("status"),
                this.intParam(params, "page", 0),
                this.intParam(params, "size", 20));
    }

    @GetMapping("/staff")
    public ResponseEntity<Page<UserDto>> staff(@RequestParam Map<String, String> params) {
        return this.users(
                "STAFF",
                params.get("search"),
                params.get("departmentId") != null ? Long.parseLong(params.get("departmentId")) : null,
                params.get("status"),
                this.intParam(params, "page", 0),
                this.intParam(params, "size", 20));
    }

    private int intParam(Map<String, String> params, String key, int def) {
        try {
            return params.get(key) != null ? Integer.parseInt(params.get(key)) : def;
        } catch (Exception e) {
            return def;
        }
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
        return ResponseEntity.ok(this.userService.getById(id));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @RequestBody UserDto request,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.userService.updateUser(id, request, admin.getUsername()));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<UserDto> setStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal UserDetails admin) {
        AccountStatus status = AccountStatus.valueOf(body.get("status").toUpperCase());
        return ResponseEntity.ok(this.userService.setStatus(id, status, admin.getUsername()));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails admin) {
        this.userService.deleteUser(id, admin.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/users/bulk-delete")
    public ResponseEntity<List<Map<String, Object>>> bulkDelete(
            @RequestBody Map<String, List<Long>> body,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.userService.deleteUsers(body.get("ids"), admin.getUsername()));
    }

    @GetMapping("/users/{id}/details")
    public ResponseEntity<Map<String, Object>> userDetails(@PathVariable Long id) {
        return ResponseEntity.ok(this.userService.userDetails(id));
    }

    @GetMapping("/users/{id}/resume")
    public ResponseEntity<Resource> resume(@PathVariable Long id) {
        String path = this.userService.studentResumePath(id);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        Resource res = this.fileStorageService.load(path);
        String name = path.substring(path.lastIndexOf('/') + 1);
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.')).toLowerCase() : "";
        MediaType mediaType = ".pdf".equals(ext)
                ? MediaType.APPLICATION_PDF
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Content-Disposition", "inline; filename=\"resume" + ext + "\"")
                .body(res);
    }

    @GetMapping("/users/{id}/credential")
    public ResponseEntity<CredentialViewResponse> userCredential(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.userService.viewInitialCredential(id, admin.getUsername()));
    }

    @PostMapping("/users/{id}/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails admin) {
        String temp = this.userService.resetPassword(id, admin.getUsername());
        return ResponseEntity.ok(Map.of(
                "temporaryPassword", temp,
                "message", "Password reset. Share this temporary password securely."));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentDto>> departments() {
        return ResponseEntity.ok(this.departmentService.listAll());
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentDto> createDepartment(
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        DepartmentDto dto = this.departmentService.create(request);
        this.activityLogService.log(admin.getUsername(), "DEPARTMENT_CREATED", "Created dept " + dto.getCode());
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<DepartmentDto> updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        DepartmentDto dto = this.departmentService.update(id, request);
        this.activityLogService.log(admin.getUsername(), "DEPARTMENT_UPDATED", "Updated dept " + dto.getCode());
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/departments/{id}/hod")
    public ResponseEntity<DepartmentDto> assignHod(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body,
            @AuthenticationPrincipal UserDetails admin) {
        DepartmentDto dto = this.departmentService.assignHod(id, body.get("userId"));
        this.activityLogService.log(admin.getUsername(), "HOD_ASSIGNED", "Assigned HOD " + dto.getHodEmail() + " to dept " + dto.getCode());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/departments/{id}/hod-candidates")
    public ResponseEntity<List<Map<String, Object>>> hodCandidates(@PathVariable Long id) {
        Department dept = this.departmentRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Department not found"));
        return ResponseEntity.ok(this.userRepository.findAll().stream()
                .filter(u -> (u.getRole() == Role.STAFF || u.getRole() == Role.HOD) && u.getAccountStatus() == AccountStatus.ACTIVE)
                .filter(u -> u.getDepartment() == null
                        || !u.getDepartment().getId().equals(dept.getId())
                        || dept.getHodId() == null
                        || !dept.getHodId().equals(u.getId()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("name", u.getName());
                    m.put("email", u.getEmail());
                    m.put("role", u.getRole().name());
                    m.put("department", u.getDepartment() != null ? u.getDepartment().getCode() : null);
                    return m;
                })
                .collect(Collectors.toList()));
    }

    @PatchMapping("/departments/{id}/status")
    public ResponseEntity<DepartmentDto> departmentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserDetails admin) {
        DepartmentDto dto = this.departmentService.setActive(id, Boolean.TRUE.equals(body.get("active")));
        this.activityLogService.log(admin.getUsername(), "DEPARTMENT_STATUS", "Dept " + dto.getCode() + " active=" + dto.isActive());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/accounts/history")
    public ResponseEntity<Page<AccountCreationHistory>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(this.historyRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size)));
    }
}
