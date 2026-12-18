package com.campusone.controller;

import com.campusone.dto.CampusEventDto;
import com.campusone.dto.CampusEventRequest;
import com.campusone.dto.ClassAssignmentRequest;
import com.campusone.dto.SubjectAssignmentRequest;
import com.campusone.dto.SubjectDto;
import com.campusone.dto.SubjectRequest;
import com.campusone.dto.TimetableEntryDto;
import com.campusone.dto.TimetableEntryRequest;
import com.campusone.entity.Department;
import com.campusone.entity.StaffClassAssignment;
import com.campusone.entity.StaffSubjectAssignment;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.StaffClassAssignmentRepository;
import com.campusone.repository.StaffSubjectAssignmentRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import com.campusone.service.ContentService;
import com.campusone.service.TimetableService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/academic")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAcademicController {
    private final SubjectRepository subjectRepository;
    private final TimetableService timetableService;
    private final ContentService contentService;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final StaffSubjectAssignmentRepository subjectAssignmentRepository;
    private final StaffClassAssignmentRepository classAssignmentRepository;

    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectDto>> subjects(@RequestParam(required = false) Long departmentId) {
        List<Subject> list = departmentId != null
                ? this.subjectRepository.findByDepartmentId(departmentId)
                : this.subjectRepository.findAll();
        return ResponseEntity.ok(list.stream().map(this::toSubject).toList());
    }

    @PostMapping("/subjects")
    public ResponseEntity<SubjectDto> createSubject(@RequestBody SubjectRequest req) {
        Department dept = this.departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> ApiException.notFound("Department not found"));
        if (this.subjectRepository.findByCodeIgnoreCase(req.getCode()).isPresent()) {
            throw ApiException.conflict("Subject code already exists");
        }
        Subject s = this.subjectRepository.save(Subject.builder()
                .code(req.getCode().toUpperCase())
                .name(req.getName())
                .department(dept)
                .semester(req.getSemester())
                .active(true)
                .build());
        return ResponseEntity.ok(this.toSubject(s));
    }

    @PutMapping("/subjects/{id}")
    public ResponseEntity<SubjectDto> updateSubject(@PathVariable Long id, @RequestBody SubjectRequest req) {
        Subject s = this.subjectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        s.setCode(req.getCode().toUpperCase());
        s.setName(req.getName());
        s.setSemester(req.getSemester());
        return ResponseEntity.ok(this.toSubject(this.subjectRepository.save(s)));
    }

    @DeleteMapping("/subjects/{id}")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id) {
        Subject s = this.subjectRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        s.setActive(false);
        this.subjectRepository.save(s);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/timetable")
    public ResponseEntity<List<TimetableEntryDto>> timetable(
            @RequestParam Long departmentId,
            @RequestParam Integer semester) {
        return ResponseEntity.ok(this.timetableService.forDepartment(departmentId, semester));
    }

    @PostMapping("/timetable")
    public ResponseEntity<TimetableEntryDto> createTimetable(
            @Valid @RequestBody TimetableEntryRequest req,
            @AuthenticationPrincipal UserDetails admin) {
        User u = this.userRepository.findByEmail(admin.getUsername()).orElseThrow();
        return ResponseEntity.ok(this.timetableService.create(u, req));
    }

    @PutMapping("/timetable/{id}")
    public ResponseEntity<TimetableEntryDto> updateTimetable(
            @PathVariable Long id,
            @Valid @RequestBody TimetableEntryRequest req,
            @AuthenticationPrincipal UserDetails admin) {
        User u = this.userRepository.findByEmail(admin.getUsername()).orElseThrow();
        return ResponseEntity.ok(this.timetableService.update(u, id, req));
    }

    @DeleteMapping("/timetable/{id}")
    public ResponseEntity<Void> deleteTimetable(@PathVariable Long id) {
        this.timetableService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/timetable")
    public ResponseEntity<Map<String, Object>> deleteAllTimetable(
            @RequestParam Long departmentId,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String section) {
        this.timetableService.deleteAll(departmentId, semester, section);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    @PostMapping("/timetable/bulk")
    public ResponseEntity<List<Map<String, Object>>> bulkTimetable(
            @RequestBody List<TimetableEntryRequest> entries,
            @AuthenticationPrincipal UserDetails admin) {
        User u = this.userRepository.findByEmail(admin.getUsername()).orElseThrow();
        return ResponseEntity.ok(this.timetableService.bulkCreate(u, entries));
    }

    @GetMapping("/events")
    public ResponseEntity<List<CampusEventDto>> events() {
        return ResponseEntity.ok(this.contentService.allUpcoming());
    }

    @PostMapping("/events")
    public ResponseEntity<CampusEventDto> createEvent(
            @Valid @RequestBody CampusEventRequest req,
            @AuthenticationPrincipal UserDetails admin) {
        User u = this.userRepository.findByEmail(admin.getUsername()).orElseThrow();
        return ResponseEntity.ok(this.contentService.createEvent(u, req));
    }

    @GetMapping("/staff/{staffId}/assignments")
    public ResponseEntity<Map<String, Object>> staffAssignments(@PathVariable Long staffId) {
        this.userRepository.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("Staff not found"));
        List<Map<String, Object>> subjects = this.subjectAssignmentRepository.findByStaffId(staffId).stream()
                .map(a -> Map.<String, Object>of(
                        "subjectId", a.getSubject().getId(),
                        "code", a.getSubject().getCode(),
                        "name", a.getSubject().getName(),
                        "semester", a.getSemester()))
                .toList();
        List<Map<String, Object>> classes = this.classAssignmentRepository.findByStaffId(staffId).stream()
                .map(c -> Map.<String, Object>of(
                        "departmentId", c.getDepartment().getId(),
                        "departmentCode", c.getDepartment().getCode(),
                        "semester", c.getSemester(),
                        "section", c.getSection()))
                .toList();
        return ResponseEntity.ok(Map.of("subjects", subjects, "classes", classes));
    }

    @PostMapping("/staff/{staffId}/subject-assignments")
    public ResponseEntity<Void> assignSubject(
            @PathVariable Long staffId,
            @RequestBody SubjectAssignmentRequest req) {
        User staff = this.userRepository.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("Staff not found"));
        Subject subject = this.subjectRepository.findById(req.getSubjectId())
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        if (!this.subjectAssignmentRepository.existsByStaffIdAndSubjectIdAndSemester(staffId, req.getSubjectId(), req.getSemester())) {
            this.subjectAssignmentRepository.save(StaffSubjectAssignment.builder()
                    .staff(staff)
                    .subject(subject)
                    .semester(req.getSemester())
                    .section(req.getSection())
                    .build());
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/staff/{staffId}/subject-assignments/{subjectId}/{semester}")
    public ResponseEntity<Void> unassignSubject(
            @PathVariable Long staffId,
            @PathVariable Long subjectId,
            @PathVariable Integer semester) {
        this.subjectAssignmentRepository.deleteByStaffIdAndSubjectIdAndSemester(staffId, subjectId, semester);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/staff/{staffId}/class-assignments")
    public ResponseEntity<Void> assignClass(
            @PathVariable Long staffId,
            @RequestBody ClassAssignmentRequest req) {
        User staff = this.userRepository.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("Staff not found"));
        Department dept = this.departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> ApiException.notFound("Department not found"));
        String section = req.getSection() != null ? req.getSection() : "A";
        if (!this.classAssignmentRepository.existsByStaffIdAndDepartmentIdAndSemesterAndSection(
                staffId, dept.getId(), req.getSemester(), section)) {
            this.classAssignmentRepository.save(StaffClassAssignment.builder()
                    .staff(staff)
                    .staffId(staff.getId())
                    .department(dept)
                    .departmentId(dept.getId())
                    .semester(req.getSemester())
                    .section(section)
                    .build());
        }
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/staff/{staffId}/class-assignments")
    public ResponseEntity<Void> clearClassAssignments(@PathVariable Long staffId) {
        this.classAssignmentRepository.deleteByStaffId(staffId);
        return ResponseEntity.noContent().build();
    }

    private SubjectDto toSubject(Subject s) {
        return SubjectDto.builder()
                .id(s.getId())
                .code(s.getCode())
                .name(s.getName())
                .semester(s.getSemester())
                .build();
    }
}
