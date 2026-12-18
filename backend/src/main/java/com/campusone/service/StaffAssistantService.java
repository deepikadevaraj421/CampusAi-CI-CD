package com.campusone.service;

import com.campusone.dto.AssistantResponse;
import com.campusone.entity.Arrear;
import com.campusone.entity.Department;
import com.campusone.entity.InternalMark;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.repository.ArrearRepository;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.SubjectRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffAssistantService {
    private final AcademicService academicService;
    private final ContentService contentService;
    private final StaffScopeService staffScopeService;
    private final StudentProfileRepository profileRepository;
    private final StudentSkillRepository skillRepository;
    private final HackathonRepository hackathonRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final ArrearRepository arrearRepository;
    private final AttendanceRepository attendanceRepository;
    private final SubjectRepository subjectRepository;
    private final DepartmentRepository departmentRepository;
    private final RagAssistantService ragAssistantService;

    public AssistantResponse ask(User staff, String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);
        if ((q.matches(".*(domain|placement|cloud|devops|datascience|data science|java|python|cyber|leetcode|skillrack|hackathon|resume|skill).*")
                && q.matches(".*(show|find|which|students|filter|profile).*"))
                || q.contains("primary domain") || q.contains("secondary domain") || q.contains("third domain")) {
            return this.placementAnswer(staff, q);
        }
        if (q.matches(".*(top|highest|best| topper|performing).*")) {
            return this.topStudents(staff, q);
        }
        if (q.matches(".*(lowest|weakest|need.*improvement|bottom).*")) {
            return this.lowestMarks(staff, q);
        }
        if (q.matches(".*(arrear|backlog).*")) {
            return this.arrearsAnswer(staff);
        }
        if (q.matches(".*(attendance|75%|below).*") && !q.contains("and ")) {
            return this.attendanceAnswer(staff, q);
        }
        if (q.matches(".*(announcement|notice).*") && !q.contains("summarize")) {
            return this.announcementsAnswer(staff);
        }
        return this.ragAssistantService.askStaff(staff, question);
    }

    private AssistantResponse topStudents(User staff, String q) {
        List<User> scoped = this.staffScopeService.scopedStudents(staff);
        List<Map<String, Object>> rows = scoped.stream()
                .map(u -> {
                    List<InternalMark> ims = this.internalMarkRepository.findByStudentId(u.getId());
                    if (ims.isEmpty()) {
                        return null;
                    }
                    double avg = ims.stream()
                            .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                            .average()
                            .orElse(0.0);
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("student", u.getName());
                    row.put("email", u.getEmail());
                    row.put("avgInternalPct", (double) Math.round(avg * 10.0) / 10.0);
                    row.put("arrears", this.arrearRepository.countByStudentIdAndStatus(u.getId(), Arrear.Status.ACTIVE));
                    return row;
                })
                .filter(Objects::nonNull)
                .sorted((a, b) -> Double.compare((Double) b.get("avgInternalPct"), (Double) a.get("avgInternalPct")))
                .limit(10L)
                .collect(Collectors.toList());
        if (rows.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No internal marks have been published yet for your students.")
                    .intent("TOP_STUDENTS")
                    .build();
        }
        return AssistantResponse.builder()
                .answer("Top performing students in your scope (by average internal marks %):")
                .intent("TOP_STUDENTS")
                .columns(List.of("student", "email", "avgInternalPct", "arrears"))
                .table(rows)
                .build();
    }

    private AssistantResponse lowestMarks(User staff, String q) {
        Department dept = staff.scopeDepartment();
        Subject found = null;
        if (dept != null) {
            for (Subject s : this.subjectRepository.findByDepartmentId(dept.getId())) {
                if (q.contains(s.getName().toLowerCase()) || q.contains(s.getCode().toLowerCase())) {
                    found = s;
                    break;
                }
            }
        }
        Subject target = found;
        List<User> scoped = this.staffScopeService.scopedStudents(staff);
        Set<Long> scopedIds = scoped.stream().map(User::getId).collect(Collectors.toSet());
        List<InternalMark> marks = this.internalMarkRepository.findAll().stream()
                .filter(m -> m.getStudent() != null && scopedIds.contains(m.getStudent().getId())
                        && (target == null || (m.getSubject() != null && m.getSubject().getId().equals(target.getId()))))
                .collect(Collectors.toList());
        if (marks.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No internal marks found" + (target != null ? " for " + target.getName() : "") + " yet.")
                    .intent("LOWEST_MARKS")
                    .build();
        }
        Map<Long, List<InternalMark>> byStudent = marks.stream()
                .collect(Collectors.groupingBy(m -> m.getStudent().getId()));
        List<Map<String, Object>> rows = byStudent.entrySet().stream()
                .map(en -> {
                    List<InternalMark> list = en.getValue();
                    double avg = list.stream()
                            .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                            .average()
                            .orElse(0.0);
                    User s = list.get(0).getStudent();
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("student", s.getName());
                    row.put("email", s.getEmail());
                    row.put("avgPct", (double) Math.round(avg * 10.0) / 10.0);
                    row.put("subjects", list.size());
                    return row;
                })
                .sorted((a, b) -> Double.compare((Double) a.get("avgPct"), (Double) b.get("avgPct")))
                .limit(10L)
                .collect(Collectors.toList());
        return AssistantResponse.builder()
                .answer("Students needing improvement" + (target != null ? " in " + target.getName() : "") + ":")
                .intent("LOWEST_MARKS")
                .columns(List.of("student", "email", "avgPct", "subjects"))
                .table(rows)
                .build();
    }

    private AssistantResponse arrearsAnswer(User staff) {
        List<User> scoped = this.staffScopeService.scopedStudents(staff);
        List<Map<String, Object>> rows = scoped.stream()
                .map(u -> {
                    long c = this.arrearRepository.countByStudentIdAndStatus(u.getId(), Arrear.Status.ACTIVE);
                    if (c == 0L) {
                        return null;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("student", u.getName());
                    row.put("email", u.getEmail());
                    row.put("arrears", c);
                    return row;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (rows.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No students in your scope have active arrears.")
                    .intent("ARREARS")
                    .build();
        }
        return AssistantResponse.builder()
                .answer("Students with active arrears:")
                .intent("ARREARS")
                .columns(List.of("student", "email", "arrears"))
                .table(rows)
                .build();
    }

    private AssistantResponse attendanceAnswer(User staff, String q) {
        double threshold = q.contains("75") ? 75.0 : 75.0;
        List<User> scoped = this.staffScopeService.scopedStudents(staff);
        List<Map<String, Object>> rows = scoped.stream()
                .map(u -> {
                    double pct = this.attendancePct(u.getId());
                    if (pct < 0.0 || pct >= threshold) {
                        return null;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("student", u.getName());
                    row.put("email", u.getEmail());
                    row.put("attendancePct", (double) Math.round(pct * 10.0) / 10.0);
                    return row;
                })
                .filter(Objects::nonNull)
                .sorted((a, b) -> Double.compare((Double) a.get("attendancePct"), (Double) b.get("attendancePct")))
                .collect(Collectors.toList());
        if (rows.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No students in your scope are below " + (int) threshold + "% attendance.")
                    .intent("ATTENDANCE")
                    .build();
        }
        return AssistantResponse.builder()
                .answer("Students below " + (int) threshold + "% attendance:")
                .intent("ATTENDANCE")
                .columns(List.of("student", "email", "attendancePct"))
                .table(rows)
                .build();
    }

    private double attendancePct(Long studentId) {
        List<Object[]> counts = this.attendanceRepository.countByStatusForStudent(studentId);
        long total = counts.stream().mapToLong(r -> ((Number) r[1]).longValue()).sum();
        if (total == 0L) {
            return -1.0;
        }
        long present = counts.stream()
                .filter(r -> !"ABSENT".equals(String.valueOf(r[0])))
                .mapToLong(r -> ((Number) r[1]).longValue())
                .sum();
        return (double) present * 100.0 / (double) total;
    }

    private AssistantResponse announcementsAnswer(User staff) {
        var list = this.contentService.visibleAnnouncements(staff, this.staffProfileSemester(staff));
        if (list.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No announcements found.")
                    .intent("ANNOUNCEMENTS")
                    .build();
        }
        List<Map<String, Object>> table = list.stream().limit(10L).map(a -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("title", a.getTitle());
            row.put("priority", a.getPriority());
            row.put("department", a.getDepartmentName());
            return row;
        }).collect(Collectors.toList());
        return AssistantResponse.builder()
                .answer("Recent announcements:")
                .intent("ANNOUNCEMENTS")
                .columns(List.of("title", "priority", "department"))
                .table(table)
                .build();
    }

    private Integer staffProfileSemester(User staff) {
        return null;
    }

    private AssistantResponse placementAnswer(User staff, String q) {
        List<User> scoped = this.staffScopeService.scopedStudents(staff);
        Set<Long> ids = scoped.stream().map(User::getId).collect(Collectors.toSet());
        Department deptFilter = null;
        for (Department d : this.departmentRepository.findAll()) {
            if (q.contains(d.getCode().toLowerCase()) || q.contains(d.getName().toLowerCase())) {
                deptFilter = d;
                break;
            }
        }
        boolean wantResume = q.contains("resume");
        boolean wantNoArrears = q.contains("no arrear") || q.contains("zero arrear") || q.contains("without arrear");
        boolean wantLeetcode = q.contains("leetcode");
        boolean wantHackathon = q.contains("hackathon");
        String domain = this.extractDomain(q);
        String domainSlot = this.domainSlot(q);
        String skill = this.extractSkill(q);
        List<StudentProfile> profiles = this.profileRepository.findAllWithUser().stream()
                .filter(p -> p.getUser() != null && ids.contains(p.getUserId()))
                .collect(Collectors.toList());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (StudentProfile p2 : profiles) {
            User u = p2.getUser();
            if (deptFilter != null && (u.getDepartment() == null || !u.getDepartment().getId().equals(deptFilter.getId()))) {
                continue;
            }
            if (domain != null && !this.domainMatches(p2, domain, domainSlot)) {
                continue;
            }
            if (wantResume && p2.getResumePath() == null) {
                continue;
            }
            if (wantNoArrears && this.arrearRepository.countByStudentIdAndStatus(u.getId(), Arrear.Status.ACTIVE) > 0L) {
                continue;
            }
            if (wantLeetcode && p2.getLeetcodeUsername() == null) {
                continue;
            }
            if (wantHackathon && this.hackathonRepository.countByStudentId(u.getId()) == 0L) {
                continue;
            }
            if (skill != null && this.skillRepository.findByStudentId(u.getId()).stream()
                    .noneMatch(s -> s.getSkill().toLowerCase().contains(skill))) {
                continue;
            }
            rows.add(this.profileRow(u, p2));
        }
        if (rows.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No students in your authorized scope match those filters. Try broadening the criteria or check that profiles have been completed by students.")
                    .intent("PLACEMENT_FILTER")
                    .build();
        }
        return AssistantResponse.builder()
                .answer("Matching students (" + rows.size() + "):")
                .intent("PLACEMENT_FILTER")
                .columns(List.of("student", "email", "department", "primaryDomain", "secondaryDomain", "leetcode", "skills", "hackathons", "resume", "arrears"))
                .table(rows)
                .build();
    }

    private Map<String, Object> profileRow(User u, StudentProfile p) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("student", u.getName());
        row.put("studentId", u.getId());
        row.put("email", u.getEmail());
        row.put("department", u.getDepartment() != null ? u.getDepartment().getCode() : "");
        row.put("primaryDomain", p.getPrimaryDomain());
        row.put("secondaryDomain", p.getSecondaryDomain());
        row.put("leetcode", p.getLeetcodeUsername() != null
                ? p.getLeetcodeUsername() + (p.isLeetcodeVerified() ? " (verified)" : " (self-reported)")
                : "—");
        row.put("leetcodeSolved", p.getLeetcodeSolved() != null ? p.getLeetcodeSolved() : "—");
        row.put("skills", this.skillRepository.findByStudentId(u.getId()).stream()
                .map(StudentSkill::getSkill)
                .collect(Collectors.joining(", ")));
        row.put("hackathons", this.hackathonRepository.countByStudentId(u.getId()));
        row.put("resume", p.getResumePath() != null ? "Yes" : "No");
        row.put("arrears", this.arrearRepository.countByStudentIdAndStatus(u.getId(), Arrear.Status.ACTIVE));
        return row;
    }

    private boolean domainMatches(StudentProfile p, String domain, String slot) {
        String norm = domain.toLowerCase(Locale.ROOT);
        if ("primary".equals(slot)) {
            return p.getPrimaryDomain() != null && p.getPrimaryDomain().toLowerCase(Locale.ROOT).contains(norm);
        }
        if ("secondary".equals(slot)) {
            return p.getSecondaryDomain() != null && p.getSecondaryDomain().toLowerCase(Locale.ROOT).contains(norm);
        }
        if ("third".equals(slot)) {
            return p.getThirdDomain() != null && p.getThirdDomain().toLowerCase(Locale.ROOT).contains(norm);
        }
        return (p.getPrimaryDomain() != null && p.getPrimaryDomain().toLowerCase(Locale.ROOT).contains(norm))
                || (p.getSecondaryDomain() != null && p.getSecondaryDomain().toLowerCase(Locale.ROOT).contains(norm))
                || (p.getThirdDomain() != null && p.getThirdDomain().toLowerCase(Locale.ROOT).contains(norm));
    }

    private String domainSlot(String q) {
        if (q.contains("primary")) {
            return "primary";
        }
        if (q.contains("secondary")) {
            return "secondary";
        }
        if (q.contains("third")) {
            return "third";
        }
        return null;
    }

    private String extractDomain(String q) {
        String[] domains = new String[]{
                "artificial intelligence", "machine learning", "cloud computing", "cloud",
                "devops", "full stack", "fullstack", "data science", "datascience",
                "data analytics", "dataanalytics", "cybersecurity", "cyber security",
                "java development", "java", "python development", "python",
                "embedded systems", "embedded"
        };
        for (String d : domains) {
            if (q.contains(d)) {
                return d;
            }
        }
        return null;
    }

    private String extractSkill(String q) {
        if (!q.contains("skill")) {
            return null;
        }
        Matcher m = Pattern.compile(
                "skills?\\s+(?:in|like|of|with)?\\s*([a-z0-9+# ]+?)(?:\\s+(and|with|who|that|resume|leetcode|hackathon|domain|students|show|find|no|good|arrear)|[?.!]|$)",
                Pattern.CASE_INSENSITIVE
        ).matcher(q);
        return m.find() ? m.group(1).trim() : null;
    }
}
