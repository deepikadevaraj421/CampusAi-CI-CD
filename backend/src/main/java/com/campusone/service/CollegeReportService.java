package com.campusone.service;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Arrear;
import com.campusone.entity.Attendance;
import com.campusone.entity.Department;
import com.campusone.entity.InternalMark;
import com.campusone.entity.Role;
import com.campusone.entity.SemesterMark;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.User;
import com.campusone.repository.AnnouncementRepository;
import com.campusone.repository.ArrearRepository;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.SemesterMarkRepository;
import com.campusone.repository.StaffSubjectAssignmentRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.StudyMaterialRepository;
import com.campusone.repository.TimetableRepository;
import com.campusone.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CollegeReportService {
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final SemesterMarkRepository semesterMarkRepository;
    private final AttendanceRepository attendanceRepository;
    private final ArrearRepository arrearRepository;
    private final StaffSubjectAssignmentRepository staffSubjectAssignmentRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final AnnouncementRepository announcementRepository;
    private final TimetableRepository timetableRepository;

    private record ReportSnapshot(
            List<User> allUsers,
            List<StudentProfile> allProfiles,
            List<StudentSkill> allSkills,
            List<InternalMark> allInternals,
            List<SemesterMark> allSemMarks,
            List<Attendance> allAttendance,
            List<Arrear> allArrears) {
    }

    public Map<String, Object> report(Long departmentId, Integer admissionYear, String academicYear, Integer semester) {
        ReportSnapshot snap = new ReportSnapshot(
                userRepository.findAll(),
                studentProfileRepository.findAll(),
                studentSkillRepository.findAll(),
                internalMarkRepository.findAll(),
                semesterMarkRepository.findAll(),
                attendanceRepository.findAll(),
                arrearRepository.findAll()
        );
        List<User> students = filterStudents(snap.allUsers(), departmentId, admissionYear);
        List<User> staff = filterStaff(snap.allUsers(), departmentId);
        Set<Long> studentIds = students.stream().map(User::getId).collect(Collectors.toSet());
        List<Department> depts = departmentRepository.findAll().stream().filter(Department::isActive).toList();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("generatedAt", Instant.now());
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("departmentId", departmentId);
        filters.put("admissionYear", admissionYear);
        filters.put("academicYear", academicYear);
        filters.put("semester", semester);
        out.put("filters", filters);
        out.put("summary", summary(snap, students, staff, depts));
        out.put("departments", deptTable(snap, depts, students, staff));
        out.put("studentPerformance", studentPerformance(snap, students, studentIds, semester));
        out.put("staffPerformance", staffPerformance(snap, staff, depts));
        out.put("trends", trends(snap, students, studentIds));
        out.put("readiness", readiness(snap, studentIds));
        return out;
    }

    private List<User> filterStudents(List<User> allUsers, Long deptId, Integer year) {
        return allUsers.stream()
                .filter(u -> u.getRole() == Role.STUDENT && u.getAccountStatus() == AccountStatus.ACTIVE)
                .filter(u -> deptId == null || (u.getDepartment() != null && u.getDepartment().getId().equals(deptId)))
                .filter(u -> year == null || Objects.equals(u.getAdmissionYear(), year))
                .toList();
    }

    private List<User> filterStaff(List<User> allUsers, Long deptId) {
        return allUsers.stream()
                .filter(u -> u.getRole() == Role.STAFF && u.getAccountStatus() == AccountStatus.ACTIVE)
                .filter(u -> deptId == null || (u.getDepartment() != null && u.getDepartment().getId().equals(deptId)))
                .toList();
    }

    private Map<String, Object> summary(ReportSnapshot snap, List<User> students, List<User> staff, List<Department> depts) {
        Set<Long> studentIds = students.stream().map(User::getId).collect(Collectors.toSet());
        long profiles = snap.allProfiles().stream().filter(p -> studentIds.contains(p.getUserId())).count();
        long resumes = snap.allProfiles().stream().filter(p -> p.getResumePath() != null && studentIds.contains(p.getUserId())).count();
        Set<Long> withMarkIds = snap.allInternals().stream().map(InternalMark::getStudentId).collect(Collectors.toSet());
        snap.allSemMarks().stream().map(SemesterMark::getStudentId).forEach(withMarkIds::add);
        long withMarks = studentIds.stream().filter(withMarkIds::contains).count();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalStudents", students.size());
        m.put("totalStaff", staff.size());
        m.put("totalDepartments", depts.size());
        m.put("totalAccounts", (long) snap.allUsers().size());
        m.put("studentProfilesCompleted", profiles);
        m.put("resumesUploaded", resumes);
        m.put("studentsWithAcademicRecords", withMarks);
        return m;
    }

    private List<Map<String, Object>> deptTable(ReportSnapshot snap, List<Department> depts, List<User> students, List<User> staff) {
        Map<Long, List<User>> stuByDept = students.stream()
                .filter(u -> u.getDepartment() != null)
                .collect(Collectors.groupingBy(u -> u.getDepartment().getId()));
        Map<Long, List<User>> staByDept = staff.stream()
                .filter(u -> u.getDepartment() != null)
                .collect(Collectors.groupingBy(u -> u.getDepartment().getId()));
        return depts.stream().map(d -> {
            List<User> ds = stuByDept.getOrDefault(d.getId(), List.of());
            List<User> ts = staByDept.getOrDefault(d.getId(), List.of());
            Set<Long> ids = ds.stream().map(User::getId).collect(Collectors.toSet());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", d.getCode());
            m.put("name", d.getName());
            m.put("students", ds.size());
            m.put("staff", ts.size());
            m.put("avgScorePct", avgScorePct(snap, ids));
            m.put("passPct", passPct(snap, ids));
            m.put("avgAttendancePct", avgAttendancePct(snap, ids));
            m.put("activeArrears", activeArrears(snap, ids));
            m.put("resumePct", resumePct(snap, ids));
            return m;
        }).collect(Collectors.toList());
    }

    private Map<String, Object> studentPerformance(ReportSnapshot snap, List<User> students, Set<Long> ids, Integer semester) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("averageScorePct", avgScorePct(snap, ids));
        m.put("passPct", passPct(snap, ids));
        TreeMap<Integer, List<Double>> bySem = new TreeMap<>();
        for (SemesterMark sm : snap.allSemMarks()) {
            if (!ids.contains(sm.getStudentId()) || sm.getMarks() == null || sm.getMaxMarks() == null
                    || sm.getMaxMarks().signum() == 0 || (semester != null && !Objects.equals(sm.getSemester(), semester))) {
                continue;
            }
            bySem.computeIfAbsent(sm.getSemester(), k -> new ArrayList<>())
                    .add(sm.getMarks().doubleValue() / sm.getMaxMarks().doubleValue() * 100.0);
        }
        m.put("semesterTrend", bySem.entrySet().stream().map(e -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("semester", e.getKey());
            r.put("avgPct", Math.round(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0);
            r.put("entries", e.getValue().size());
            return r;
        }).collect(Collectors.toList()));

        Map<Long, List<Double>> pcts = new HashMap<>();
        for (InternalMark im : snap.allInternals()) {
            if (!ids.contains(im.getStudentId()) || im.getMarks() == null || im.getMaxMarks() == null || im.getMaxMarks().signum() == 0) continue;
            pcts.computeIfAbsent(im.getStudentId(), k -> new ArrayList<>())
                    .add(im.getMarks().doubleValue() / im.getMaxMarks().doubleValue() * 100.0);
        }
        for (SemesterMark sm : snap.allSemMarks()) {
            if (!ids.contains(sm.getStudentId()) || sm.getMarks() == null || sm.getMaxMarks() == null || sm.getMaxMarks().signum() == 0) continue;
            pcts.computeIfAbsent(sm.getStudentId(), k -> new ArrayList<>())
                    .add(sm.getMarks().doubleValue() / sm.getMaxMarks().doubleValue() * 100.0);
        }
        Map<Long, Double> stuAvg = new HashMap<>();
        pcts.forEach((k, v) -> stuAvg.put(k, v.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)));

        Map<Long, List<Attendance>> attByStu = snap.allAttendance().stream()
                .filter(a -> ids.contains(a.getStudentId()))
                .collect(Collectors.groupingBy(Attendance::getStudentId));
        Map<Long, Double> attPct = new HashMap<>();
        attByStu.forEach((k, v) -> {
            long present = v.stream().filter(a -> a.getStatus() != Attendance.Status.ABSENT).count();
            attPct.put(k, Math.round((double) present * 1000.0 / (double) v.size()) / 10.0);
        });

        m.put("highPerformers", stuAvg.entrySet().stream()
                .filter(e -> pcts.get(e.getKey()).size() >= 3)
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(5L)
                .map(e -> {
                    User u = students.stream().filter(s -> s.getId().equals(e.getKey())).findFirst().orElse(null);
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("name", u != null ? u.getName() : null);
                    r.put("email", u != null ? u.getEmail() : null);
                    r.put("avgPct", Math.round(e.getValue() * 10.0) / 10.0);
                    return r;
                }).collect(Collectors.toList()));

        Set<Long> arrearStu = snap.allArrears().stream()
                .filter(a -> a.getStatus() == Arrear.Status.ACTIVE && ids.contains(a.getStudentId()))
                .map(Arrear::getStudentId)
                .collect(Collectors.toSet());
        List<Map<String, Object>> support = students.stream().filter(u -> {
            Double ap = stuAvg.get(u.getId());
            Double at = attPct.get(u.getId());
            boolean lowAtt = at != null && at < 75.0;
            boolean lowMarks = ap != null && ap < 40.0;
            return lowAtt || lowMarks || arrearStu.contains(u.getId());
        }).map(u -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", u.getName());
            r.put("email", u.getEmail());
            r.put("avgPct", stuAvg.containsKey(u.getId()) ? Math.round(stuAvg.get(u.getId()) * 10.0) / 10.0 : null);
            r.put("attendancePct", attPct.get(u.getId()));
            r.put("activeArrears", arrearStu.contains(u.getId()));
            return r;
        }).collect(Collectors.toList());

        m.put("studentsNeedingSupport", support);
        m.put("supportCount", support.size());
        m.put("attendanceBelow75", attPct.values().stream().filter(v -> v < 75.0).count());
        m.put("activeArrears", arrearStu.size());
        m.put("formula", "Support = attendance<75% OR avg marks<40% OR active arrears; High performer = top-5 avg with >=3 entries");
        return m;
    }

    private Map<String, Object> staffPerformance(ReportSnapshot snap, List<User> staff, List<Department> depts) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalStaff", staff.size());
        Set<Long> staffIds = staff.stream().map(User::getId).collect(Collectors.toSet());
        Map<Long, List<User>> byDept = staff.stream()
                .filter(u -> u.getDepartment() != null)
                .collect(Collectors.groupingBy(u -> u.getDepartment().getId()));
        m.put("departmentCounts", depts.stream().map(d -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("code", d.getCode());
            r.put("staff", byDept.getOrDefault(d.getId(), List.of()).size());
            return r;
        }).collect(Collectors.toList()));
        var allTimetables = timetableRepository.findAll();
        m.put("subjectAssignments", staffSubjectAssignmentRepository.findAll().stream().filter(a -> staffIds.contains(a.getStaffId())).count());
        m.put("timetableEntries", allTimetables.stream().filter(t -> t.getFacultyId() != null && staffIds.contains(t.getFacultyId())).count());
        m.put("substituteAssignments", allTimetables.stream().filter(t -> t.getSubstituteFacultyId() != null && staffIds.contains(t.getSubstituteFacultyId())).count());
        m.put("attendanceMarked", snap.allAttendance().stream().filter(a -> a.getMarkedById() != null && staffIds.contains(a.getMarkedById())).count());
        m.put("internalMarksUpdated", snap.allInternals().stream().filter(x -> x.getUpdatedById() != null && staffIds.contains(x.getUpdatedById())).count());
        m.put("semesterMarksUpdated", snap.allSemMarks().stream().filter(x -> x.getUpdatedById() != null && staffIds.contains(x.getUpdatedById())).count());
        m.put("materialsUploaded", studyMaterialRepository.findAll().stream().filter(x -> x.getUploadedById() != null && staffIds.contains(x.getUploadedById())).count());
        m.put("announcementsPublished", announcementRepository.findAll().stream().filter(x -> x.getPublishedById() != null && staffIds.contains(x.getPublishedById())).count());
        m.put("note", "Activity counts are measurable administrative workload only — not a teaching-quality score.");
        return m;
    }

    private Map<String, Object> trends(ReportSnapshot snap, List<User> students, Set<Long> ids) {
        Map<String, Object> m = new LinkedHashMap<>();
        Map<Integer, Long> arrBySem = snap.allArrears().stream()
                .filter(a -> a.getStatus() == Arrear.Status.ACTIVE && ids.contains(a.getStudentId()))
                .collect(Collectors.groupingBy(Arrear::getSemester, Collectors.counting()));
        m.put("arrearsBySemester", arrBySem.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> Map.<String, Number>of("semester", e.getKey(), "count", e.getValue()))
                .collect(Collectors.toList()));
        Map<String, Long> attStatus = snap.allAttendance().stream()
                .filter(a -> ids.contains(a.getStudentId()))
                .collect(Collectors.groupingBy(a -> a.getStatus().name(), Collectors.counting()));
        m.put("attendanceByStatus", attStatus);
        TreeMap<Integer, List<Double>> batchPcts = new TreeMap<>();
        Map<Long, Integer> yearById = students.stream()
                .filter(u -> u.getAdmissionYear() != null)
                .collect(Collectors.toMap(User::getId, User::getAdmissionYear));
        for (SemesterMark sm : snap.allSemMarks()) {
            Integer y = yearById.get(sm.getStudentId());
            if (y == null || sm.getMarks() == null || sm.getMaxMarks() == null || sm.getMaxMarks().signum() == 0) continue;
            batchPcts.computeIfAbsent(y, k -> new ArrayList<>())
                    .add(sm.getMarks().doubleValue() / sm.getMaxMarks().doubleValue() * 100.0);
        }
        m.put("batchComparison", batchPcts.entrySet().stream().map(e -> {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("admissionYear", e.getKey());
            r.put("avgPct", Math.round(e.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0);
            r.put("students", students.stream().filter(s -> Objects.equals(s.getAdmissionYear(), e.getKey())).count());
            return r;
        }).collect(Collectors.toList()));
        return m;
    }

    private Map<String, Object> readiness(ReportSnapshot snap, Set<Long> ids) {
        Map<String, Object> m = new LinkedHashMap<>();
        int n = Math.max(ids.size(), 1);
        long resumes = snap.allProfiles().stream().filter(p -> p.getResumePath() != null && ids.contains(p.getUserId())).count();
        Set<Long> skillStudentIds = snap.allSkills().stream().map(StudentSkill::getStudentId).collect(Collectors.toSet());
        long skills = ids.stream().filter(skillStudentIds::contains).count();
        long coding = snap.allProfiles().stream().filter(p -> p.getLeetcodeUsername() != null && !p.getLeetcodeUsername().isBlank() && ids.contains(p.getUserId())).count();
        m.put("totalStudents", ids.size());
        m.put("resumesUploaded", resumes);
        m.put("resumePct", Math.round((double) resumes * 100.0 / (double) n));
        m.put("skillProfiles", skills);
        m.put("skillProfilePct", Math.round((double) skills * 100.0 / (double) n));
        m.put("codingProfiles", coding);
        m.put("codingProfilePct", Math.round((double) coding * 100.0 / (double) n));
        m.put("certifications", "No certification records in the system yet");
        m.put("placedStudents", "No placement records in the system yet");
        m.put("note", "Placement eligibility is not assumed from resume uploads.");
        return m;
    }

    private Double avgScorePct(ReportSnapshot snap, Set<Long> ids) {
        List<Double> pcts = new ArrayList<>();
        for (InternalMark im : snap.allInternals()) {
            if (!ids.contains(im.getStudentId()) || im.getMaxMarks() == null || im.getMaxMarks().signum() <= 0 || im.getMarks() == null) continue;
            pcts.add(im.getMarks().doubleValue() / im.getMaxMarks().doubleValue() * 100.0);
        }
        for (SemesterMark sm : snap.allSemMarks()) {
            if (!ids.contains(sm.getStudentId()) || sm.getMaxMarks() == null || sm.getMaxMarks().signum() <= 0 || sm.getMarks() == null) continue;
            pcts.add(sm.getMarks().doubleValue() / sm.getMaxMarks().doubleValue() * 100.0);
        }
        return pcts.isEmpty() ? null : Math.round(pcts.stream().mapToDouble(Double::doubleValue).average().orElse(0.0) * 10.0) / 10.0;
    }

    private Double passPct(ReportSnapshot snap, Set<Long> ids) {
        Map<Long, List<Double>> byStu = new HashMap<>();
        for (SemesterMark sm : snap.allSemMarks()) {
            if (!ids.contains(sm.getStudentId()) || sm.getMaxMarks() == null || sm.getMaxMarks().signum() == 0 || sm.getMarks() == null) continue;
            byStu.computeIfAbsent(sm.getStudentId(), k -> new ArrayList<>())
                    .add(sm.getMarks().doubleValue() / sm.getMaxMarks().doubleValue() * 100.0);
        }
        if (byStu.isEmpty()) {
            return null;
        }
        long passed = byStu.values().stream()
                .filter(v -> v.stream().mapToDouble(Double::doubleValue).average().orElse(0.0) >= 40.0)
                .count();
        return Math.round((double) passed * 1000.0 / (double) byStu.size()) / 10.0;
    }

    private Double avgAttendancePct(ReportSnapshot snap, Set<Long> ids) {
        List<Attendance> att = snap.allAttendance().stream()
                .filter(a -> ids.contains(a.getStudentId())).toList();
        if (att.isEmpty()) {
            return null;
        }
        long present = att.stream().filter(a -> a.getStatus() != Attendance.Status.ABSENT).count();
        return Math.round((double) present * 1000.0 / (double) att.size()) / 10.0;
    }

    private long activeArrears(ReportSnapshot snap, Set<Long> ids) {
        return snap.allArrears().stream()
                .filter(a -> a.getStatus() == Arrear.Status.ACTIVE && ids.contains(a.getStudentId()))
                .count();
    }

    private Double resumePct(ReportSnapshot snap, Set<Long> ids) {
        if (ids.isEmpty()) {
            return null;
        }
        long resumes = snap.allProfiles().stream()
                .filter(p -> p.getResumePath() != null && ids.contains(p.getUserId()))
                .count();
        return Math.round((double) resumes * 1000.0 / (double) ids.size()) / 10.0;
    }
}
