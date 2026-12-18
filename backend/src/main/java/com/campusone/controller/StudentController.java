package com.campusone.controller;

import com.campusone.dto.AnnouncementDto;
import com.campusone.dto.AssistantRequest;
import com.campusone.dto.AssistantResponse;
import com.campusone.dto.AttendanceRecordDto;
import com.campusone.dto.AttendanceSummaryDto;
import com.campusone.dto.CampusEventDto;
import com.campusone.dto.HackathonDto;
import com.campusone.dto.HackathonRequest;
import com.campusone.dto.StudentOverviewDto;
import com.campusone.dto.StudentProfileDto;
import com.campusone.dto.StudentProfileUpdateRequest;
import com.campusone.dto.StudyMaterialDto;
import com.campusone.dto.SubjectMarksDto;
import com.campusone.dto.TimetableEntryDto;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import com.campusone.service.AcademicService;
import com.campusone.service.ContentService;
import com.campusone.service.CurrentUserService;
import com.campusone.service.FileStorageService;
import com.campusone.service.StudentAssistantService;
import com.campusone.service.StudentProfileService;
import com.campusone.service.TimetableService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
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
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {
    private final CurrentUserService currentUserService;
    private final AcademicService academicService;
    private final StudentProfileService profileService;
    private final ContentService contentService;
    private final TimetableService timetableService;
    private final StudentAssistantService assistantService;
    private final FileStorageService fileStorageService;

    @GetMapping("/overview")
    public ResponseEntity<StudentOverviewDto> overview() {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        StudentProfileDto profile = this.profileService.getProfile(s);
        Integer sem = profile.getCurrentSemester();
        double attPct = this.academicService.attendancePct(s);
        double intAvg = this.academicService.internalAverage(s);
        return ResponseEntity.ok(StudentOverviewDto.builder()
                .id(s.getId())
                .name(s.getName())
                .email(s.getEmail())
                .departmentName(profile.getDepartmentName())
                .departmentCode(profile.getDepartmentCode())
                .admissionYear(s.getAdmissionYear())
                .currentSemester(sem)
                .attendancePercentage(attPct >= 0.0 ? attPct : null)
                .internalAverage(intAvg >= 0.0 ? intAvg : null)
                .arrearCount(this.academicService.arrearCount(s))
                .recentAnnouncements(this.contentService.visibleAnnouncements(s, sem).stream().limit(5L).toList())
                .upcomingEvents(this.contentService.upcomingEvents(s).stream().limit(5L).toList())
                .recentMaterials(this.contentService.visibleMaterials(s, sem).stream().limit(5L).toList())
                .build());
    }

    @GetMapping("/attendance/summary")
    public ResponseEntity<List<AttendanceSummaryDto>> attendanceSummary() {
        return ResponseEntity.ok(this.academicService.attendanceSummary(this.currentUserService.requireRole(Role.STUDENT)));
    }

    @GetMapping("/attendance")
    public ResponseEntity<List<AttendanceRecordDto>> attendance(
            @RequestParam(required = false) Integer semester,
            @RequestParam(required = false) String academicYear) {
        return ResponseEntity.ok(this.academicService.attendanceDetail(
                this.currentUserService.requireRole(Role.STUDENT), semester, academicYear));
    }

    @GetMapping("/marks")
    public ResponseEntity<List<SubjectMarksDto>> marks(@RequestParam(required = false) Integer semester) {
        return ResponseEntity.ok(this.academicService.marksForSemester(
                this.currentUserService.requireRole(Role.STUDENT), semester));
    }

    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementDto>> announcements(@RequestParam(required = false) Integer semester) {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        Integer sem = semester != null ? semester : this.profileService.getProfile(s).getCurrentSemester();
        return ResponseEntity.ok(this.contentService.visibleAnnouncements(s, sem));
    }

    @GetMapping("/materials")
    public ResponseEntity<List<StudyMaterialDto>> materials(@RequestParam(required = false) Integer semester) {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        Integer sem = semester != null ? semester : this.profileService.getProfile(s).getCurrentSemester();
        return ResponseEntity.ok(this.contentService.visibleMaterials(s, sem));
    }

    @GetMapping("/events")
    public ResponseEntity<List<CampusEventDto>> events() {
        return ResponseEntity.ok(this.contentService.upcomingEvents(this.currentUserService.requireRole(Role.STUDENT)));
    }

    @GetMapping("/timetable")
    public ResponseEntity<List<TimetableEntryDto>> timetable(@RequestParam(required = false) Integer semester) {
        return ResponseEntity.ok(this.timetableService.forStudentOrStaff(
                this.currentUserService.requireRole(Role.STUDENT), semester));
    }

    @GetMapping("/timetable/today")
    public ResponseEntity<List<TimetableEntryDto>> timetableToday() {
        return ResponseEntity.ok(this.timetableService.todayFor(this.currentUserService.requireRole(Role.STUDENT)));
    }

    @GetMapping("/profile")
    public ResponseEntity<StudentProfileDto> profile() {
        return ResponseEntity.ok(this.profileService.getProfile(this.currentUserService.requireRole(Role.STUDENT)));
    }

    @PutMapping("/profile")
    public ResponseEntity<StudentProfileDto> updateProfile(@Valid @RequestBody StudentProfileUpdateRequest req) {
        return ResponseEntity.ok(this.profileService.updateProfile(this.currentUserService.requireRole(Role.STUDENT), req));
    }

    @PostMapping("/profile/resume")
    public ResponseEntity<Map<String, String>> uploadResume(@RequestParam("file") MultipartFile file) {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        String path = this.profileService.uploadResume(s, file);
        return ResponseEntity.ok(Map.of(
                "path", path,
                "fileName", file.getOriginalFilename() != null ? file.getOriginalFilename() : "resume"));
    }

    @DeleteMapping("/profile/resume")
    public ResponseEntity<Void> deleteResume() {
        this.profileService.deleteResume(this.currentUserService.requireRole(Role.STUDENT));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profile/resume/download")
    public ResponseEntity<Resource> downloadResume() {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        String path = this.profileService.resumePath(s);
        if (path == null) {
            return ResponseEntity.notFound().build();
        }
        return this.fileDownload(path, this.profileService.getProfile(s).getResumeFileName());
    }

    @PostMapping("/profile/hackathons")
    public ResponseEntity<HackathonDto> addHackathon(@Valid @RequestBody HackathonRequest req) {
        return ResponseEntity.ok(this.profileService.addHackathon(this.currentUserService.requireRole(Role.STUDENT), req));
    }

    @DeleteMapping("/profile/hackathons/{id}")
    public ResponseEntity<Void> deleteHackathon(@PathVariable Long id) {
        this.profileService.deleteHackathon(this.currentUserService.requireRole(Role.STUDENT), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/profile/hackathons/{id}/certificate")
    public ResponseEntity<Map<String, String>> uploadCertificate(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        String path = this.profileService.uploadHackathonCertificate(s, id, file);
        return ResponseEntity.ok(Map.of("path", path));
    }

    @GetMapping("/profile/domain-options")
    public ResponseEntity<List<String>> domainOptions() {
        return ResponseEntity.ok(this.profileService.domainOptions());
    }

    @PostMapping("/assistant")
    public ResponseEntity<AssistantResponse> assistant(@RequestBody AssistantRequest req) {
        User s = this.currentUserService.requireRole(Role.STUDENT);
        return ResponseEntity.ok(this.assistantService.ask(s, req.getQuestion()));
    }

    private ResponseEntity<Resource> fileDownload(String path, String fileName) {
        Resource res = this.fileStorageService.load(path);
        String name = (fileName != null ? fileName : path).toLowerCase();
        MediaType mediaType = name.endsWith(".pdf")
                ? MediaType.APPLICATION_PDF
                : (name.endsWith(".docx")
                        ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                        : (name.endsWith(".doc")
                                ? MediaType.parseMediaType("application/msword")
                                : MediaType.APPLICATION_OCTET_STREAM));
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header("Content-Disposition", "attachment; filename=\"" + (fileName != null ? fileName : "download") + "\"")
                .body(res);
    }
}
