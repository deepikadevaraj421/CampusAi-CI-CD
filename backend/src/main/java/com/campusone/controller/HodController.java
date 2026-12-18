package com.campusone.controller;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.StaffDepartmentAccess;
import com.campusone.entity.User;
import com.campusone.repository.AnnouncementRepository;
import com.campusone.repository.StaffDepartmentAccessRepository;
import com.campusone.repository.UserRepository;
import com.campusone.service.CurrentUserService;
import com.campusone.service.DepartmentAccessService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hod")
@PreAuthorize("hasRole('HOD')")
@RequiredArgsConstructor
public class HodController {
    private final CurrentUserService currentUserService;
    private final DepartmentAccessService departmentAccessService;
    private final UserRepository userRepository;
    private final StaffDepartmentAccessRepository accessRepository;
    private final AnnouncementRepository announcementRepository;

    private User hod() {
        return this.currentUserService.requireRole(Role.HOD);
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> overview() {
        User h = this.hod();
        Department dept = this.departmentAccessService.hodDepartment(h);
        List<User> deptStaff = this.userRepository.findByRoleAndDepartmentIdOrderByName(Role.STAFF, dept.getId());
        List<User> deptStudents = this.userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT
                        && u.getAccountStatus() == AccountStatus.ACTIVE
                        && u.getDepartment() != null
                        && u.getDepartment().getId().equals(dept.getId()))
                .collect(Collectors.toList());
        long withAccess = deptStaff.size();
        long crossDeptGrants = this.accessRepository.findByDepartmentIdAndStatus(dept.getId(), StaffDepartmentAccess.Status.ACTIVE).size();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("hodName", h.getName());
        m.put("hodEmail", h.getEmail());
        m.put("departmentId", dept.getId());
        m.put("departmentCode", dept.getCode());
        m.put("departmentName", dept.getName());
        m.put("totalStudents", deptStudents.size());
        m.put("totalStaff", deptStaff.size());
        m.put("staffWithAccess", withAccess);
        m.put("staffWithoutAccess", 0);
        m.put("crossDepartmentGrants", crossDeptGrants);
        m.put("announcements", this.announcementRepository.findAllByOrderByPublishedAtDesc().stream()
                .filter(a -> a.getDepartment() == null || a.getDepartment().getId().equals(dept.getId()))
                .limit(5L)
                .map(a -> {
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("id", a.getId());
                    r.put("title", a.getTitle());
                    r.put("priority", a.getPriority() != null ? a.getPriority().name() : null);
                    r.put("publishedAt", a.getPublishedAt());
                    return r;
                })
                .collect(Collectors.toList()));
        return ResponseEntity.ok(m);
    }

    @GetMapping("/staff")
    public ResponseEntity<List<Map<String, Object>>> staff() {
        User h = this.hod();
        return ResponseEntity.ok(this.departmentAccessService.staffAccessList(h));
    }

    @GetMapping("/staff/candidates")
    public ResponseEntity<List<Map<String, Object>>> candidates(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(this.departmentAccessService.grantableStaff(this.hod(), search));
    }

    @GetMapping("/access-records")
    public ResponseEntity<List<Map<String, Object>>> accessRecords() {
        return ResponseEntity.ok(this.departmentAccessService.grantedStaffList(this.hod()));
    }

    @PostMapping("/staff/{staffId}/grant")
    public ResponseEntity<Map<String, Object>> grant(
            @PathVariable Long staffId,
            @RequestBody(required = false) Map<String, Long> body) {
        StaffDepartmentAccess a = this.departmentAccessService.grant(
                this.hod(), staffId, body != null ? body.get("departmentId") : null);
        return ResponseEntity.ok(Map.of(
                "staffId", a.getStaff().getId(),
                "department", a.getDepartment().getCode(),
                "status", a.getStatus().name()));
    }

    @PostMapping("/staff/{staffId}/revoke")
    public ResponseEntity<Void> revoke(
            @PathVariable Long staffId,
            @RequestBody(required = false) Map<String, Long> body) {
        this.departmentAccessService.revoke(
                this.hod(), staffId, body != null ? body.get("departmentId") : null);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> profile() {
        User h = this.hod();
        Department dept = this.departmentAccessService.hodDepartment(h);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", h.getName());
        m.put("email", h.getEmail());
        m.put("departmentCode", dept.getCode());
        m.put("departmentName", dept.getName());
        return ResponseEntity.ok(m);
    }
}
