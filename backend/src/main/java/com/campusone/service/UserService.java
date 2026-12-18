package com.campusone.service;

import com.campusone.dto.CredentialViewResponse;
import com.campusone.dto.UserDto;
import com.campusone.entity.AccountStatus;
import com.campusone.entity.Arrear;
import com.campusone.entity.Attendance;
import com.campusone.entity.CredentialStatus;
import com.campusone.entity.HackathonAchievement;
import com.campusone.entity.InternalMark;
import com.campusone.entity.Role;
import com.campusone.entity.SemesterMark;
import com.campusone.entity.StaffProfile;
import com.campusone.entity.StaffSubjectAssignment;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.AnnouncementRepository;
import com.campusone.repository.ArrearRepository;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.CampusEventRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.RefreshTokenRepository;
import com.campusone.repository.SemesterMarkRepository;
import com.campusone.repository.StaffClassAssignmentRepository;
import com.campusone.repository.StaffDepartmentAccessRepository;
import com.campusone.repository.StaffProfileRepository;
import com.campusone.repository.StaffSubjectAssignmentRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.StudyMaterialRepository;
import com.campusone.repository.TimetableRepository;
import com.campusone.repository.UserRepository;
import com.campusone.util.PasswordGenerator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final HackathonRepository hackathonRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final StaffSubjectAssignmentRepository staffSubjectAssignmentRepository;
    private final StaffClassAssignmentRepository staffClassAssignmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final SemesterMarkRepository semesterMarkRepository;
    private final ArrearRepository arrearRepository;
    private final TimetableRepository timetableRepository;
    private final AnnouncementRepository announcementRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final CampusEventRepository campusEventRepository;
    private final CredentialCryptoService credentialCryptoService;
    private final StaffDepartmentAccessRepository staffDepartmentAccessRepository;
    private final DepartmentRepository departmentRepository;

    public Page<UserDto> search(Role role, String search, Long departmentId, AccountStatus status, Pageable pageable) {
        return userRepository.search(role, search, departmentId, status, pageable).map(this::toDto);
    }

    public UserDto getById(Long id) {
        return toDto(userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found")));
    }

    public UserDto updateUser(Long id, UserDto request, String adminEmail) {
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName().trim());
        }
        if (request.getInitial() != null) {
            user.setInitial(request.getInitial());
        }
        if (request.getAdmissionYear() != null) {
            user.setAdmissionYear(request.getAdmissionYear());
        }
        userRepository.save(user);
        activityLogService.log(adminEmail, "USER_UPDATED", "Updated user " + user.getEmail());
        return toDto(user);
    }

    public UserDto setStatus(Long id, AccountStatus status, String adminEmail) {
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        user.setAccountStatus(status);
        userRepository.save(user);
        activityLogService.log(adminEmail, "USER_STATUS_CHANGED", user.getEmail() + " -> " + status);
        return toDto(user);
    }

    public String resetPassword(Long id, String adminEmail) {
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        String temp = PasswordGenerator.generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temp));
        user.setMustChangePassword(false);
        user.setInitialPasswordEnc(credentialCryptoService.encrypt(temp));
        user.setCredentialStatus(CredentialStatus.AVAILABLE);
        userRepository.save(user);
        activityLogService.log(adminEmail, "PASSWORD_RESET", "Password reset for " + user.getEmail());
        return temp;
    }

    public CredentialViewResponse viewInitialCredential(Long id, String adminEmail) {
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        CredentialViewResponse res = new CredentialViewResponse();
        res.setUserId(user.getId());
        res.setName(user.getName());
        res.setEmail(user.getEmail());
        res.setRole(user.getRole().name());
        res.setDepartment(user.getDepartment() != null ? user.getDepartment().getName() : null);
        CredentialStatus status = user.getCredentialStatus() != null ? user.getCredentialStatus() : CredentialStatus.UNAVAILABLE;
        res.setStatus(status.name());
        if (status == CredentialStatus.AVAILABLE && user.getInitialPasswordEnc() != null) {
            res.setInitialPassword(credentialCryptoService.decrypt(user.getInitialPasswordEnc()));
        }
        activityLogService.log(adminEmail, "PASSWORD_VIEWED", "Viewed initial credential status for " + user.getEmail());
        return res;
    }

    public void deleteUser(Long id, String adminEmail) {
        User user = userRepository.findById(id).orElseThrow(() -> ApiException.notFound("User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw ApiException.badRequest("Admin accounts cannot be deleted");
        }
        User admin = userRepository.findByEmailIgnoreCase(adminEmail)
                .orElseThrow(() -> ApiException.unauthorized("Admin not found"));
        if (admin.getId().equals(id)) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        Long uid = user.getId();
        refreshTokenRepository.deleteByUserId(uid);
        studentSkillRepository.deleteByStudentId(uid);
        hackathonRepository.deleteByStudentId(uid);
        studentProfileRepository.deleteById(uid);
        staffProfileRepository.deleteById(uid);
        staffSubjectAssignmentRepository.deleteByStaffId(uid);
        staffClassAssignmentRepository.deleteByStaffId(uid);
        attendanceRepository.deleteByStudentId(uid);
        internalMarkRepository.deleteByStudentId(uid);
        semesterMarkRepository.deleteByStudentId(uid);
        arrearRepository.deleteByStudentId(uid);
        attendanceRepository.clearMarkedBy(uid);
        internalMarkRepository.clearUpdatedBy(uid);
        semesterMarkRepository.clearUpdatedBy(uid);
        timetableRepository.clearFacultyReferences(uid);
        staffDepartmentAccessRepository.deleteByStaffId(uid);
        staffDepartmentAccessRepository.clearGrantedBy(uid);
        departmentRepository.clearHod(uid);
        announcementRepository.reassignPublishedBy(uid, admin);
        studyMaterialRepository.reassignUploadedBy(uid, admin);
        campusEventRepository.reassignCreatedBy(uid, admin);
        userRepository.delete(user);
        activityLogService.log(adminEmail, "USER_DELETED", "Deleted " + user.getRole() + " account " + user.getEmail());
    }

    public List<Map<String, Object>> deleteUsers(List<Long> ids, String adminEmail) {
        List<Map<String, Object>> results = new ArrayList<>();
        if (ids == null) {
            return results;
        }
        for (Long id : ids) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            try {
                User u = userRepository.findById(id).orElse(null);
                row.put("name", u != null ? u.getName() : null);
                row.put("email", u != null ? u.getEmail() : null);
                deleteUser(id, adminEmail);
                row.put("success", true);
            } catch (Exception e) {
                row.put("success", false);
                row.put("message", e.getMessage() != null ? e.getMessage() : "Delete failed");
            }
            results.add(row);
        }
        return results;
    }

    public Map<String, Object> userDetails(Long id) {
        User u = userRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", u.getId());
        out.put("name", u.getName());
        out.put("email", u.getEmail());
        out.put("role", u.getRole().name());
        out.put("initial", u.getInitial());
        out.put("admissionYear", u.getAdmissionYear());
        out.put("accountStatus", u.getAccountStatus().name());
        out.put("mustChangePassword", u.isMustChangePassword());
        out.put("credentialStatus", u.getCredentialStatus() != null ? u.getCredentialStatus().name() : "UNAVAILABLE");
        out.put("createdAt", u.getCreatedAt());
        if (u.getDepartment() != null) {
            out.put("departmentId", u.getDepartment().getId());
            out.put("departmentCode", u.getDepartment().getCode());
            out.put("departmentName", u.getDepartment().getName());
        }
        if (u.getRole() == Role.STUDENT) {
            StudentProfile p = studentProfileRepository.findByUserId(u.getId()).orElse(null);
            if (p != null) {
                Map<String, Object> prof = new LinkedHashMap<>();
                prof.put("phone", p.getPhone());
                prof.put("registerNumber", p.getRegisterNumber());
                prof.put("dateOfBirth", p.getDateOfBirth());
                prof.put("address", p.getAddress());
                prof.put("currentSemester", p.getCurrentSemester());
                prof.put("primaryDomain", p.getPrimaryDomain());
                prof.put("secondaryDomain", p.getSecondaryDomain());
                prof.put("thirdDomain", p.getThirdDomain());
                prof.put("leetcodeUsername", p.getLeetcodeUsername());
                prof.put("leetcodeUrl", p.getLeetcodeUrl());
                prof.put("leetcodeRank", p.getLeetcodeRank());
                prof.put("leetcodeSolved", p.getLeetcodeSolved());
                prof.put("skillrackUsername", p.getSkillrackUsername());
                prof.put("skillrackUrl", p.getSkillrackUrl());
                prof.put("skillrackStats", p.getSkillrackStats());
                prof.put("resumeFileName", p.getResumeFileName());
                prof.put("resumeUploadedAt", p.getResumeUploadedAt());
                prof.put("profileImagePath", p.getProfileImagePath());
                out.put("studentProfile", prof);
            }
            out.put("skills", studentSkillRepository.findByStudentId(u.getId()).stream().map(StudentSkill::getSkill).toList());
            out.put("hackathons", hackathonRepository.findByStudentIdOrderByYearDesc(u.getId()).stream().map(h -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", h.getName());
                m.put("year", h.getYear());
                m.put("achievementType", h.getAchievementType() != null ? h.getAchievementType().name() : null);
                return m;
            }).toList());
            out.put("academic", studentAcademic(u.getId()));
            out.put("attendanceSummary", studentAttendanceSummary(u.getId()));
            out.put("profileCompletion", studentCompletion(u, p));
        } else if (u.getRole() == Role.STAFF) {
            StaffProfile p = staffProfileRepository.findByUserId(u.getId()).orElse(null);
            if (p != null) {
                Map<String, Object> prof = new LinkedHashMap<>();
                prof.put("phone", p.getPhone());
                prof.put("designation", p.getDesignation());
                prof.put("staffId", p.getStaffId());
                prof.put("qualification", p.getQualification());
                prof.put("experienceYears", p.getExperienceYears());
                prof.put("profileImagePath", p.getProfileImagePath());
                out.put("staffProfile", prof);
            }
            out.put("teaching", staffTeaching(u.getId()));
            out.put("activity", staffActivity(u.getId()));
        }
        return out;
    }

    private Map<String, Object> studentAcademic(Long studentId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<InternalMark> internals = internalMarkRepository.findByStudentId(studentId);
        List<SemesterMark> externals = semesterMarkRepository.findByStudentId(studentId);
        List<Arrear> arrears = arrearRepository.findByStudentId(studentId);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (InternalMark m : internals) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("semester", m.getSemester());
            r.put("subjectCode", m.getSubject() != null ? m.getSubject().getCode() : null);
            r.put("subjectName", m.getSubject() != null ? m.getSubject().getName() : null);
            r.put("type", "INTERNAL");
            r.put("assessment", m.getAssessment());
            r.put("marks", m.getMarks());
            r.put("maxMarks", m.getMaxMarks());
            r.put("percentage", pct(m.getMarks(), m.getMaxMarks()));
            rows.add(r);
        }
        for (SemesterMark m : externals) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("semester", m.getSemester());
            r.put("subjectCode", m.getSubject() != null ? m.getSubject().getCode() : null);
            r.put("subjectName", m.getSubject() != null ? m.getSubject().getName() : null);
            r.put("type", "SEMESTER");
            r.put("assessment", "Semester Exam");
            r.put("marks", m.getMarks());
            r.put("maxMarks", m.getMaxMarks());
            r.put("percentage", pct(m.getMarks(), m.getMaxMarks()));
            rows.add(r);
        }
        rows.sort((a, b) -> {
            int c = Integer.compare((Integer) a.get("semester"), (Integer) b.get("semester"));
            return c != 0 ? c : String.valueOf(a.get("subjectCode")).compareTo(String.valueOf(b.get("subjectCode")));
        });
        Map<Integer, List<Double>> bySem = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            Double p = (Double) r.get("percentage");
            if (p != null) {
                bySem.computeIfAbsent((Integer) r.get("semester"), k -> new ArrayList<>()).add(p);
            }
        }
        List<Map<String, Object>> semSummary = bySem.entrySet().stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("semester", e.getKey());
            m.put("averagePercentage", Math.round(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0);
            m.put("entries", e.getValue().size());
            return m;
        }).collect(Collectors.toList());
        long subjectsAttempted = externals.size();
        long passed = externals.stream().filter(m -> {
            Double p = pct(m.getMarks(), m.getMaxMarks());
            return p != null && p >= 40.0;
        }).count();
        long failed = subjectsAttempted - passed;
        OptionalDouble avgOpt = rows.stream()
                .map(r -> (Double) r.get("percentage"))
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();
        Double overallAvg = avgOpt.isPresent() ? Math.round(avgOpt.getAsDouble() * 10.0) / 10.0 : null;
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalEntries", rows.size());
        summary.put("semesterExams", subjectsAttempted);
        summary.put("passedSubjects", passed);
        summary.put("failedSubjects", failed);
        summary.put("averagePercentage", overallAvg);
        summary.put("activeArrears", arrears.stream().filter(a -> a.getStatus() == Arrear.Status.ACTIVE).count());
        summary.put("clearedArrears", arrears.stream().filter(a -> a.getStatus() == Arrear.Status.CLEARED).count());
        summary.put("formula", "Pass = percentage >= 40%; Average = mean of all marks percentages");
        List<Map<String, Object>> arrearList = arrears.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("subjectCode", a.getSubject() != null ? a.getSubject().getCode() : null);
            m.put("subjectName", a.getSubject() != null ? a.getSubject().getName() : null);
            m.put("semester", a.getSemester());
            m.put("status", a.getStatus().name());
            return m;
        }).collect(Collectors.toList());
        out.put("entries", rows);
        out.put("semesterSummary", semSummary);
        out.put("summary", summary);
        out.put("arrears", arrearList);
        return out;
    }

    private Double pct(BigDecimal marks, BigDecimal max) {
        if (marks == null || max == null || max.signum() == 0) {
            return null;
        }
        return Math.round(marks.doubleValue() / max.doubleValue() * 1000.0) / 10.0;
    }

    private Map<String, Object> studentAttendanceSummary(Long studentId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<Attendance> all = attendanceRepository.findByStudentIdOrderBySessionDateDesc(studentId);
        long total = all.size();
        long present = all.stream().filter(a -> a.getStatus() == Attendance.Status.PRESENT).count();
        long absent = all.stream().filter(a -> a.getStatus() == Attendance.Status.ABSENT).count();
        long onDuty = all.stream().filter(a -> a.getStatus() == Attendance.Status.ON_DUTY).count();
        long leave = all.stream().filter(a -> a.getStatus() == Attendance.Status.LEAVE).count();
        long late = all.stream().filter(a -> a.getStatus() == Attendance.Status.LATE).count();
        double pctVal = total == 0L ? -1.0 : Math.round((double) (present + onDuty + leave + late) * 1000.0 / (double) total) / 10.0;
        out.put("total", total);
        out.put("present", present);
        out.put("absent", absent);
        out.put("onDuty", onDuty);
        out.put("leave", leave);
        out.put("late", late);
        out.put("percentage", pctVal < 0.0 ? null : pctVal);
        out.put("threshold", 75);
        out.put("belowThreshold", pctVal >= 0.0 && pctVal < 75.0);
        Map<Long, List<Attendance>> bySubj = all.stream()
                .filter(a -> a.getSubject() != null)
                .collect(Collectors.groupingBy(a -> a.getSubject().getId()));
        List<Map<String, Object>> subjRows = bySubj.entrySet().stream().map(e -> {
            List<Attendance> l = e.getValue();
            long p = l.stream().filter(a -> a.getStatus() != Attendance.Status.ABSENT).count();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("subjectCode", l.get(0).getSubject().getCode());
            m.put("subjectName", l.get(0).getSubject().getName());
            m.put("total", l.size());
            m.put("present", p);
            m.put("percentage", Math.round((double) p * 1000.0 / (double) l.size()) / 10.0);
            return m;
        }).collect(Collectors.toList());
        out.put("bySubject", subjRows);
        List<Map<String, Object>> recent = all.stream().limit(20L).map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("date", a.getSessionDate());
            m.put("period", a.getPeriod());
            m.put("subjectCode", a.getSubject() != null ? a.getSubject().getCode() : "Class");
            m.put("status", a.getStatus().name());
            return m;
        }).collect(Collectors.toList());
        out.put("recent", recent);
        return out;
    }

    private Map<String, Object> studentCompletion(User u, StudentProfile p) {
        List<String> missing = new ArrayList<>();
        int[] counts = {0, 0};
        BiConsumer<String, Boolean> check = (label, ok) -> {
            counts[1]++;
            if (Boolean.TRUE.equals(ok)) {
                counts[0]++;
            } else {
                missing.add(label);
            }
        };
        check.accept("Phone", p != null && p.getPhone() != null && !p.getPhone().isBlank());
        check.accept("Register Number", p != null && p.getRegisterNumber() != null && !p.getRegisterNumber().isBlank());
        check.accept("Date of Birth", p != null && p.getDateOfBirth() != null);
        check.accept("Address", p != null && p.getAddress() != null && !p.getAddress().isBlank());
        check.accept("Current Semester", p != null && p.getCurrentSemester() != null);
        check.accept("Domain", p != null && p.getPrimaryDomain() != null && !p.getPrimaryDomain().isBlank());
        check.accept("Skills", !studentSkillRepository.findByStudentId(u.getId()).isEmpty());
        check.accept("Resume", p != null && p.getResumePath() != null);
        check.accept("LeetCode profile", p != null && p.getLeetcodeUsername() != null && !p.getLeetcodeUsername().isBlank());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("percentage", Math.round((double) counts[0] * 100.0 / (double) counts[1]));
        out.put("filled", counts[0]);
        out.put("total", counts[1]);
        out.put("missing", missing);
        return out;
    }

    private Map<String, Object> staffTeaching(Long staffId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<StaffSubjectAssignment> assigns = staffSubjectAssignmentRepository.findByStaffId(staffId);
        out.put("subjectAssignments", assigns.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("subjectCode", a.getSubject() != null ? a.getSubject().getCode() : null);
            m.put("subjectName", a.getSubject() != null ? a.getSubject().getName() : null);
            m.put("semester", a.getSemester());
            m.put("section", a.getSection());
            return m;
        }).collect(Collectors.toList()));
        out.put("timetableEntries", timetableRepository.findByFacultyId(staffId).size());
        out.put("substituteEntries", timetableRepository.findAll().stream()
                .filter(t -> t.getSubstituteFacultyId() != null && t.getSubstituteFacultyId().equals(staffId))
                .count());
        return out;
    }

    private Map<String, Object> staffActivity(Long staffId) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("attendanceMarked", attendanceRepository.findAll().stream()
                .filter(a -> a.getMarkedById() != null && a.getMarkedById().equals(staffId)).count());
        out.put("internalMarksUpdated", internalMarkRepository.findAll().stream()
                .filter(m -> m.getUpdatedById() != null && m.getUpdatedById().equals(staffId)).count());
        out.put("semesterMarksUpdated", semesterMarkRepository.findAll().stream()
                .filter(m -> m.getUpdatedById() != null && m.getUpdatedById().equals(staffId)).count());
        out.put("materialsUploaded", studyMaterialRepository.findByUploadedByIdOrderByCreatedAtDesc(staffId).size());
        out.put("announcementsPublished", announcementRepository.findAllByOrderByPublishedAtDesc().stream()
                .filter(a -> a.getPublishedById() != null && a.getPublishedById().equals(staffId)).count());
        out.put("note", "Counts are measurable administrative activity only \u2014 not a teaching-quality score.");
        return out;
    }

    public String studentResumePath(Long userId) {
        User u = userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
        if (u.getRole() != Role.STUDENT) {
            return null;
        }
        return studentProfileRepository.findByUserId(userId).map(StudentProfile::getResumePath).orElse(null);
    }

    public UserDto toDto(User u) {
        UserDto dto = new UserDto();
        dto.setId(u.getId());
        dto.setName(u.getName());
        dto.setEmail(u.getEmail());
        dto.setRole(u.getRole().name());
        if (u.getDepartment() != null) {
            dto.setDepartmentId(u.getDepartment().getId());
            dto.setDepartmentCode(u.getDepartment().getCode());
            dto.setDepartmentName(u.getDepartment().getName());
        }
        dto.setAdmissionYear(u.getAdmissionYear());
        dto.setInitial(u.getInitial());
        dto.setAccountStatus(u.getAccountStatus().name());
        dto.setMustChangePassword(u.isMustChangePassword());
        dto.setCreatedAt(u.getCreatedAt());
        dto.setUpdatedAt(u.getUpdatedAt());
        return dto;
    }
}
