package com.campusone.controller;

import com.campusone.dto.AnnouncementDto;
import com.campusone.dto.AnnouncementRequest;
import com.campusone.dto.AssistantRequest;
import com.campusone.dto.AssistantResponse;
import com.campusone.dto.AttendanceRecordDto;
import com.campusone.dto.AttendanceSummaryDto;
import com.campusone.dto.BatchAttendanceRequest;
import com.campusone.dto.CampusEventDto;
import com.campusone.dto.MarkAttendanceRequest;
import com.campusone.dto.OcrTimetableResult;
import com.campusone.dto.RosterStudentDto;
import com.campusone.dto.SaveMarksRequest;
import com.campusone.dto.StaffOverviewDto;
import com.campusone.dto.StaffProfileUpdateRequest;
import com.campusone.dto.StudentProfileDto;
import com.campusone.dto.StudentRowDto;
import com.campusone.dto.StudyMaterialDto;
import com.campusone.dto.SubjectDto;
import com.campusone.dto.SubjectMarksDto;
import com.campusone.dto.TimetableEntryDto;
import com.campusone.dto.TimetableEntryRequest;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.StaffProfile;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.StaffClassAssignmentRepository;
import com.campusone.repository.StaffProfileRepository;
import com.campusone.repository.StaffSubjectAssignmentRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import com.campusone.service.AcademicService;
import com.campusone.service.AnalyticsService;
import com.campusone.service.ContentService;
import com.campusone.service.CurrentUserService;
import com.campusone.service.DepartmentAccessService;
import com.campusone.service.FileStorageService;
import com.campusone.service.StaffAssistantService;
import com.campusone.service.StaffProfileService;
import com.campusone.service.StaffScopeService;
import com.campusone.service.StudentProfileService;
import com.campusone.service.TimetableOcrService;
import com.campusone.service.TimetableService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/staff")
@PreAuthorize("hasAnyRole('STAFF','HOD')")
@RequiredArgsConstructor
public class StaffController {
    private final CurrentUserService currentUserService;
    private final AcademicService academicService;
    private final StaffScopeService staffScopeService;
    private final ContentService contentService;
    private final TimetableService timetableService;
    private final StaffAssistantService assistantService;
    private final AnalyticsService analyticsService;
    private final StudentProfileService studentProfileService;
    private final SubjectRepository subjectRepository;
    private final StaffSubjectAssignmentRepository subjectAssignmentRepository;
    private final StaffClassAssignmentRepository classAssignmentRepository;
    private final UserRepository userRepository;
    private final DepartmentAccessService departmentAccessService;
    private final StudentProfileRepository studentProfileRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final StudentSkillRepository skillRepository;
    private final HackathonRepository hackathonRepository;
    private final FileStorageService fileStorageService;
    private final TimetableOcrService timetableOcrService;
    private final StaffProfileService staffProfileService;

    private User staff() {
        User u = this.currentUserService.current();
        if (u.getRole() != Role.STAFF && u.getRole() != Role.HOD) {
            throw ApiException.unauthorized("Insufficient privileges");
        }
        return u;
    }

    private User scopedStaff(Long departmentId) {
        User s = this.staff();
        this.departmentAccessService.applyStaffScope(s, departmentId);
        return s;
    }

    @GetMapping("/overview")
    public ResponseEntity<StaffOverviewDto> overview(@RequestParam(required = false) Long departmentId) {
        User s = this.scopedStaff(departmentId);
        Department dept = s.scopeDepartment();
        Integer sem = null;
        List<SubjectDto> subjects = this.subjectAssignmentRepository.findByStaffId(s.getId()).stream()
                .map(a -> SubjectDto.builder()
                        .id(a.getSubject().getId())
                        .code(a.getSubject().getCode())
                        .name(a.getSubject().getName())
                        .semester(a.getSemester())
                        .build())
                .collect(Collectors.toList());
        List<String> classes = this.classAssignmentRepository.findByStaffId(s.getId()).stream()
                .map(c -> c.getDepartment().getCode() + " Sem" + c.getSemester() + "-" + c.getSection())
                .collect(Collectors.toList());
        StaffProfile sp = this.staffProfileRepository.findByUserId(s.getId()).orElse(null);
        return ResponseEntity.ok(StaffOverviewDto.builder()
                .id(s.getId())
                .name(s.getName())
                .email(s.getEmail())
                .departmentName(dept != null ? dept.getName() : null)
                .departmentCode(dept != null ? dept.getCode() : null)
                .designation(sp != null ? sp.getDesignation() : null)
                .assignedSubjects(subjects)
                .assignedClasses(classes)
                .totalStudentsInScope((long) this.staffScopeService.scopedStudents(s).size())
                .recentAnnouncements(this.contentService.visibleAnnouncements(s, sem).stream().limit(5L).toList())
                .upcomingEvents(this.contentService.upcomingEvents(s).stream().limit(5L).toList())
                .build());
    }

    @GetMapping("/students")
    public ResponseEntity<Page<StudentRowDto>> students(
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(this.academicService.staffStudentList(
                this.scopedStaff(departmentId), search, semester, subjectId, page, size));
    }

    @GetMapping("/students/{id}")
    public ResponseEntity<StudentProfileDto> studentProfile(
            @PathVariable Long id,
            @RequestParam(required = false) Long departmentId) {
        User student = this.staffScopeService.requireScopedStudent(this.scopedStaff(departmentId), id);
        return ResponseEntity.ok(this.studentProfileService.getProfile(student));
    }

    @GetMapping("/students/{id}/attendance")
    public ResponseEntity<List<AttendanceRecordDto>> studentAttendance(
            @PathVariable Long id,
            @RequestParam(required = false) Long departmentId) {
        User student = this.staffScopeService.requireScopedStudent(this.scopedStaff(departmentId), id);
        return ResponseEntity.ok(this.academicService.attendanceDetail(student, null, null));
    }

    @GetMapping("/students/{id}/marks")
    public ResponseEntity<List<SubjectMarksDto>> studentMarks(
            @PathVariable Long id,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long departmentId) {
        User student = this.staffScopeService.requireScopedStudent(this.scopedStaff(departmentId), id);
        return ResponseEntity.ok(this.academicService.marksForSemester(student, semester));
    }

    @GetMapping("/attendance/roster")
    public ResponseEntity<List<Map<String, Object>>> attendanceRoster(
            @RequestParam Long subjectId,
            @RequestParam String date,
            @RequestParam String period,
            @RequestParam(required = false) Long departmentId) {
        User s = this.scopedStaff(departmentId);
        this.subjectRepository.findById(subjectId)
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        if (!this.staffScopeService.canTeachSubject(s, subjectId, null)) {
            throw ApiException.unauthorized("Not assigned to this subject");
        }
        List<User> students = this.staffScopeService.scopedStudents(s);
        return ResponseEntity.ok(students.stream().map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", u.getId());
            row.put("name", u.getName());
            row.put("email", u.getEmail());
            return row;
        }).collect(Collectors.toList()));
    }

    @PostMapping("/attendance")
    public ResponseEntity<Void> markAttendance(
            @Valid @RequestBody MarkAttendanceRequest req,
            @RequestParam(required = false) Long departmentId) {
        this.academicService.markAttendance(this.scopedStaff(departmentId), req);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/attendance/summary")
    public ResponseEntity<List<AttendanceSummaryDto>> attendanceSummary(
            @RequestParam Long studentId,
            @RequestParam(required = false) Long departmentId) {
        User student = this.staffScopeService.requireScopedStudent(this.scopedStaff(departmentId), studentId);
        return ResponseEntity.ok(this.academicService.attendanceSummary(student));
    }

    @GetMapping("/subjects")
    public ResponseEntity<List<SubjectDto>> mySubjects() {
        User s = this.staff();
        return ResponseEntity.ok(this.subjectAssignmentRepository.findByStaffId(s.getId()).stream()
                .map(a -> SubjectDto.builder()
                        .id(a.getSubject().getId())
                        .code(a.getSubject().getCode())
                        .name(a.getSubject().getName())
                        .semester(a.getSemester())
                        .build())
                .collect(Collectors.toList()));
    }

    @GetMapping("/subjects/all")
    public ResponseEntity<List<SubjectDto>> departmentSubjects(@RequestParam(required = false) Long departmentId) {
        User s = this.scopedStaff(departmentId);
        Department dept = s.scopeDepartment();
        if (dept == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(this.subjectRepository.findByDepartmentId(dept.getId()).stream()
                .filter(Subject::isActive)
                .map(sub -> SubjectDto.builder()
                        .id(sub.getId())
                        .code(sub.getCode())
                        .name(sub.getName())
                        .semester(sub.getSemester())
                        .build())
                .collect(Collectors.toList()));
    }

    @GetMapping("/marks/grid")
    public ResponseEntity<List<Map<String, Object>>> marksGrid(
            @RequestParam Long subjectId,
            @RequestParam Integer semester,
            @RequestParam(required = false) Integer admissionYear,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.academicService.marksGrid(
                this.scopedStaff(departmentId), subjectId, semester, admissionYear));
    }

    @PostMapping("/marks")
    public ResponseEntity<Void> saveMarks(
            @Valid @RequestBody SaveMarksRequest req,
            @RequestParam(required = false) Long departmentId) {
        this.academicService.saveMarks(this.scopedStaff(departmentId), req);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements")
    public ResponseEntity<AnnouncementDto> publishAnnouncement(
            @Valid @RequestBody AnnouncementRequest req,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.contentService.publishAnnouncement(this.scopedStaff(departmentId), req));
    }

    @PostMapping("/materials")
    public ResponseEntity<StudyMaterialDto> uploadMaterial(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("departmentId") Long departmentId,
            @RequestParam("semester") Integer semester,
            @RequestParam(value = "subjectId", required = false) Long subjectId) {
        return ResponseEntity.ok(this.contentService.uploadMaterial(
                this.scopedStaff(departmentId), title, description, departmentId, semester, subjectId, file));
    }

    @GetMapping("/materials/mine")
    public ResponseEntity<List<StudyMaterialDto>> myMaterials() {
        return ResponseEntity.ok(this.contentService.staffMaterials(this.staff()));
    }

    @DeleteMapping("/materials/{id}")
    public ResponseEntity<Void> deleteMaterial(@PathVariable Long id) {
        this.contentService.deleteMaterial(this.staff(), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/announcements/{id}")
    public ResponseEntity<Void> deleteAnnouncement(
            @PathVariable Long id,
            @RequestParam(required = false) Long departmentId) {
        this.contentService.deleteAnnouncement(this.scopedStaff(departmentId), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementDto>> announcements(@RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.contentService.visibleAnnouncements(this.scopedStaff(departmentId), null));
    }

    @GetMapping("/events")
    public ResponseEntity<List<CampusEventDto>> events(@RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.contentService.upcomingEvents(this.scopedStaff(departmentId)));
    }

    @GetMapping("/timetable")
    public ResponseEntity<List<TimetableEntryDto>> timetable(
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.timetableService.forStudentOrStaff(this.scopedStaff(departmentId), semester));
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> myProfile() {
        return ResponseEntity.ok(this.staffProfileService.getProfile(this.staff()));
    }

    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateMyProfile(@Valid @RequestBody StaffProfileUpdateRequest req) {
        return ResponseEntity.ok(this.staffProfileService.updateProfile(this.staff(), req));
    }

    @PostMapping("/assistant")
    public ResponseEntity<AssistantResponse> assistant(
            @RequestBody AssistantRequest req,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.assistantService.ask(this.scopedStaff(departmentId), req.getQuestion()));
    }

    @GetMapping("/analytics/academic")
    public ResponseEntity<Map<String, Object>> academicAnalytics(@RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.analyticsService.academicAnalytics(this.scopedStaff(departmentId)));
    }

    @GetMapping("/analytics/placement")
    public ResponseEntity<Map<String, Object>> placementAnalytics(@RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.analyticsService.placementAnalytics(this.scopedStaff(departmentId)));
    }

    @GetMapping("/placement/students")
    public ResponseEntity<Page<StudentRowDto>> placementStudents(
            @RequestParam(required = false) String primaryDomain,
            @RequestParam(required = false) String secondaryDomain,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false) Boolean hasResume,
            @RequestParam(required = false) Boolean hasLeetcode,
            @RequestParam(required = false) Boolean hasHackathon,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long departmentId) {
        List<User> scoped = this.staffScopeService.scopedStudents(this.scopedStaff(departmentId));
        List<User> filtered = scoped.stream().filter(u -> {
            Optional<StudentProfile> pOpt = this.studentProfileRepository.findByUserId(u.getId());
            if (pOpt.isEmpty()) {
                return false;
            }
            StudentProfile p = pOpt.get();
            if (primaryDomain != null && (p.getPrimaryDomain() == null
                    || !p.getPrimaryDomain().toLowerCase().contains(primaryDomain.toLowerCase()))) {
                return false;
            }
            if (secondaryDomain != null && (p.getSecondaryDomain() == null
                    || !p.getSecondaryDomain().toLowerCase().contains(secondaryDomain.toLowerCase()))) {
                return false;
            }
            if (hasResume != null && hasResume != (p.getResumePath() != null)) {
                return false;
            }
            if (hasLeetcode != null && hasLeetcode != (p.getLeetcodeUsername() != null)) {
                return false;
            }
            if (hasHackathon != null) {
                boolean has = this.hackathonRepository.countByStudentId(u.getId()) > 0L;
                if (hasHackathon != has) {
                    return false;
                }
            }
            return skill == null || skill.isBlank() || this.skillRepository.findByStudentId(u.getId()).stream()
                    .anyMatch(s -> s.getSkill().toLowerCase().contains(skill.toLowerCase()));
        }).toList();
        int from = Math.min(page * size, filtered.size());
        int to = Math.min(from + size, filtered.size());
        List<StudentRowDto> rows = filtered.subList(from, to).stream().map(u -> {
            Optional<StudentProfile> pOpt = this.studentProfileRepository.findByUserId(u.getId());
            return StudentRowDto.builder()
                    .id(u.getId())
                    .name(u.getName())
                    .email(u.getEmail())
                    .departmentName(u.getDepartment() != null ? u.getDepartment().getName() : null)
                    .admissionYear(u.getAdmissionYear())
                    .semester(pOpt.map(StudentProfile::getCurrentSemester).orElse(null))
                    .primaryDomain(pOpt.map(StudentProfile::getPrimaryDomain).orElse(null))
                    .resumeAvailable(pOpt.map(p -> p.getResumePath() != null).orElse(false))
                    .build();
        }).collect(Collectors.toList());
        return ResponseEntity.ok(new PageImpl<>(rows, PageRequest.of(page, size), filtered.size()));
    }

    @PostMapping("/uploads")
    public ResponseEntity<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        String path = this.fileStorageService.save(file, "attachments/" + this.staff().getId());
        return ResponseEntity.ok(Map.of("path", path, "fileName", file.getOriginalFilename()));
    }

    @GetMapping("/class/roster")
    public ResponseEntity<List<RosterStudentDto>> classRoster(
            @RequestParam(required = false) Integer admissionYear,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.academicService.classRoster(
                this.scopedStaff(departmentId), admissionYear, semester));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<Map<String, Object>>> departments() {
        User s = this.staff();
        return ResponseEntity.ok(this.departmentAccessService.accessibleDepartments(s).stream()
                .filter(Department::isActive)
                .map(d -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", d.getId());
                    m.put("code", d.getCode());
                    m.put("name", d.getName());
                    m.put("home", s.getDepartment() != null && s.getDepartment().getId().equals(d.getId()));
                    return m;
                })
                .collect(Collectors.toList()));
    }

    @GetMapping("/faculty")
    public ResponseEntity<List<Map<String, Object>>> faculty(@RequestParam(required = false) Long departmentId) {
        User s = this.scopedStaff(departmentId);
        Department dept = s.scopeDepartment();
        if (dept == null) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(this.userRepository.findByRoleAndDepartmentIdOrderByName(Role.STAFF, dept.getId()).stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "name", u.getName(), "email", u.getEmail()))
                .collect(Collectors.toList()));
    }

    @PostMapping("/attendance/batch")
    public ResponseEntity<Void> markClassAttendance(
            @Valid @RequestBody BatchAttendanceRequest req,
            @RequestParam(required = false) Long departmentId) {
        this.academicService.markClassAttendance(this.scopedStaff(departmentId), req);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/attendance/history")
    public ResponseEntity<List<Map<String, Object>>> attendanceHistory(
            @RequestParam(required = false) Integer admissionYear,
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.academicService.attendanceHistory(
                this.scopedStaff(departmentId),
                admissionYear,
                semester,
                subjectId,
                from != null && !from.isBlank() ? LocalDate.parse(from) : null,
                to != null && !to.isBlank() ? LocalDate.parse(to) : null));
    }

    @PostMapping("/timetable")
    public ResponseEntity<TimetableEntryDto> createTimetable(
            @Valid @RequestBody TimetableEntryRequest req,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.timetableService.createForStaff(this.scopedStaff(departmentId), req));
    }

    @PutMapping("/timetable/{id}")
    public ResponseEntity<TimetableEntryDto> updateTimetable(
            @PathVariable Long id,
            @Valid @RequestBody TimetableEntryRequest req,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.timetableService.updateForStaff(this.scopedStaff(departmentId), id, req));
    }

    @DeleteMapping("/timetable/{id}")
    public ResponseEntity<Void> deleteTimetable(
            @PathVariable Long id,
            @RequestParam(required = false) Long departmentId) {
        this.timetableService.deleteForStaff(this.scopedStaff(departmentId), id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/timetable")
    public ResponseEntity<Map<String, Object>> deleteAllTimetable(
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String section,
            @RequestParam(required = false) Long departmentId) {
        this.timetableService.deleteAllForStaff(this.scopedStaff(departmentId), semester, section);
        return ResponseEntity.ok(Map.of("deleted", true));
    }

    @PostMapping("/timetable/bulk")
    public ResponseEntity<List<Map<String, Object>>> bulkTimetable(
            @RequestBody List<TimetableEntryRequest> entries,
            @RequestParam(required = false) Long departmentId) {
        return ResponseEntity.ok(this.timetableService.bulkCreate(this.scopedStaff(departmentId), entries));
    }

    @PostMapping("/timetable/ocr")
    public ResponseEntity<OcrTimetableResult> ocrTimetable(
            @RequestParam("file") MultipartFile file,
            @RequestParam("departmentId") Long departmentId) {
        this.scopedStaff(departmentId);
        return ResponseEntity.ok(this.timetableOcrService.extract(file, departmentId));
    }
}
