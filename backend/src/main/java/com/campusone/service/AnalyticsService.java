package com.campusone.service;

import com.campusone.entity.Arrear;
import com.campusone.entity.InternalMark;
import com.campusone.entity.Role;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.repository.ArrearRepository;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.SubjectRepository;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSkillRepository skillRepository;
    private final HackathonRepository hackathonRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final ArrearRepository arrearRepository;
    private final AttendanceRepository attendanceRepository;
    private final SubjectRepository subjectRepository;
    private final StaffScopeService staffScopeService;

    public Map<String, Object> academicAnalytics(User staff) {
        List<User> students = staffScopeService.scopedStudents(staff);
        Map<Long, StudentProfile> profiles = studentProfileRepository.findAllWithUser().stream()
                .filter(p -> p.getUser() != null && p.getUser().getRole() == Role.STUDENT)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("department", staff.scopeDepartment() != null ? staff.scopeDepartment().getName() : null);
        result.put("totalStudents", students.size());
        Map<Integer, Long> semCounts = students.stream()
                .map(u -> profiles.get(u.getId()))
                .filter(Objects::nonNull)
                .map(StudentProfile::getCurrentSemester)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        result.put("studentsBySemester", semCounts);

        List<Subject> subjects = staff.scopeDepartment() != null
                ? subjectRepository.findByDepartmentId(staff.scopeDepartment().getId())
                : List.of();
        Map<Long, String> subjectNames = subjects.stream()
                .collect(Collectors.toMap(Subject::getId, s -> s.getCode() + " " + s.getName()));
        List<InternalMark> allMarks = internalMarkRepository.findAll();
        Map<Long, Double> subjAvg = new HashMap<>();
        for (Subject s : subjects) {
            List<InternalMark> all = allMarks.stream()
                    .filter(m -> m.getSubjectId() != null && m.getSubjectId().equals(s.getId()))
                    .toList();
            if (all.isEmpty()) continue;
            double avg = all.stream()
                    .filter(m -> m.getMaxMarks() != null && m.getMaxMarks().signum() > 0 && m.getMarks() != null)
                    .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                    .average().orElse(0.0);
            subjAvg.put(s.getId(), Math.round(avg * 10.0) / 10.0);
        }
        result.put("subjectAverages", subjAvg.entrySet().stream()
                .map(e -> Map.<String, Object>of(
                        "subjectId", e.getKey(),
                        "label", subjectNames.getOrDefault(e.getKey(), String.valueOf(e.getKey())),
                        "average", e.getValue()))
                .collect(Collectors.toList()));

        List<Map<String, Object>> ranked = students.stream().map(u -> {
            List<InternalMark> ims = internalMarkRepository.findByStudentId(u.getId());
            if (ims.isEmpty()) {
                return null;
            }
            double avg = ims.stream()
                    .filter(m -> m.getMaxMarks() != null && m.getMaxMarks().signum() > 0 && m.getMarks() != null)
                    .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                    .average().orElse(0.0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", u.getId());
            row.put("name", u.getName());
            row.put("email", u.getEmail());
            row.put("average", Math.round(avg * 10.0) / 10.0);
            row.put("arrears", arrearRepository.countByStudentIdAndStatus(u.getId(), Arrear.Status.ACTIVE));
            return row;
        }).filter(Objects::nonNull)
                .sorted((a, b) -> Double.compare((Double) b.get("average"), (Double) a.get("average")))
                .collect(Collectors.toList());

        result.put("topStudents", ranked.stream().limit(10L).collect(Collectors.toList()));
        result.put("studentsNeedingSupport", ranked.stream().filter(r -> (Double) r.get("average") < 50.0).collect(Collectors.toList()));
        result.put("arrearsBySubject", arrearRepository.activeArrearsBySubject().stream()
                .filter(r -> subjectNames.containsKey((Long) r[0]))
                .map(r -> Map.<String, Object>of("subjectId", r[0], "label", subjectNames.get((Long) r[0]), "count", r[1]))
                .collect(Collectors.toList()));

        Map<String, Long> buckets = new LinkedHashMap<>();
        buckets.put("<50%", 0L);
        buckets.put("50-75%", 0L);
        buckets.put(">75%", 0L);
        for (User u : students) {
            double pct = attendancePctSafe(u.getId());
            if (pct < 0.0) continue;
            if (pct < 50.0) buckets.merge("<50%", 1L, Long::sum);
            else if (pct < 75.0) buckets.merge("50-75%", 1L, Long::sum);
            else buckets.merge(">75%", 1L, Long::sum);
        }
        result.put("attendanceDistribution", buckets);
        return result;
    }

    private double attendancePctSafe(Long studentId) {
        List<Object[]> counts = attendanceRepository.countByStatusForStudent(studentId);
        long total = counts.stream().mapToLong(r -> ((Number) r[1]).longValue()).sum();
        if (total == 0L) {
            return -1.0;
        }
        long present = counts.stream()
                .filter(r -> !"ABSENT".equals(String.valueOf(r[0])))
                .mapToLong(r -> ((Number) r[1]).longValue()).sum();
        return (double) present * 100.0 / (double) total;
    }

    public Map<String, Object> placementAnalytics(User staff) {
        List<User> students = staffScopeService.scopedStudents(staff);
        Set<Long> ids = students.stream().map(User::getId).collect(Collectors.toSet());
        List<StudentProfile> profiles = studentProfileRepository.findAllWithUser().stream()
                .filter(p -> p.getUser() != null && ids.contains(p.getUserId()))
                .collect(Collectors.toList());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalStudents", students.size());
        result.put("primaryDomains", countDomains(profiles, StudentProfile::getPrimaryDomain));
        result.put("secondaryDomains", countDomains(profiles, StudentProfile::getSecondaryDomain));
        result.put("thirdDomains", countDomains(profiles, StudentProfile::getThirdDomain));
        Map<String, Long> skills = new LinkedHashMap<>();
        for (User u : students) {
            for (StudentSkill s : skillRepository.findByStudentId(u.getId())) {
                skills.merge(s.getSkill().toLowerCase(), 1L, Long::sum);
            }
        }
        result.put("topSkills", skills.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(15L)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new)));
        result.put("leetcodeProfiles", profiles.stream().filter(p -> p.getLeetcodeUsername() != null).count());
        result.put("leetcodeVerified", profiles.stream().filter(StudentProfile::isLeetcodeVerified).count());
        result.put("skillrackProfiles", profiles.stream().filter(p -> p.getSkillrackUsername() != null).count());
        result.put("resumesUploaded", profiles.stream().filter(p -> p.getResumePath() != null).count());
        result.put("hackathonParticipants", students.stream().filter(u -> hackathonRepository.countByStudentId(u.getId()) > 0L).count());
        return result;
    }

    private Map<String, Long> countDomains(List<StudentProfile> profiles, Function<StudentProfile, String> getter) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (StudentProfile p : profiles) {
            String d = getter.apply(p);
            if (d == null || d.isBlank()) continue;
            map.merge(d, 1L, Long::sum);
        }
        return map;
    }
}
