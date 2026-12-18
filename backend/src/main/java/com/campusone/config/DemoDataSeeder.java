package com.campusone.config;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Attendance;
import com.campusone.entity.InternalMark;
import com.campusone.entity.Role;
import com.campusone.entity.SemesterMark;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.SemesterMarkRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@ConditionalOnProperty(prefix = "app.demo", name = "seed", havingValue = "true")
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SubjectRepository subjectRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final SemesterMarkRepository semesterMarkRepository;
    private final AttendanceRepository attendanceRepository;

    private static final String[] DOMAINS = {
            "Software Development", "Data Analytics", "Artificial Intelligence / Machine Learning",
            "Cloud Computing", "DevOps", "Cybersecurity", "Embedded Systems"
    };
    private static final String[] SECONDARY = {
            "Web Development", "Java Development", "Python Development",
            "Data Engineering", "MLOps", "Full Stack Development"
    };

    @Override
    public void run(ApplicationArguments args) {
        List<User> students = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT && u.getAccountStatus() == AccountStatus.ACTIVE)
                .toList();
        Map<Long, StudentProfile> profiles = studentProfileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));
        Map<Long, List<Subject>> subjectsByDept = subjectRepository.findAll().stream()
                .filter(Subject::isActive)
                .filter(s -> s.getDepartment() != null)
                .collect(Collectors.groupingBy(s -> s.getDepartment().getId()));
        Map<Long, User> staffByDept = userRepository.findAll().stream()
                .filter(u -> (u.getRole() == Role.STAFF || u.getRole() == Role.HOD) && u.getDepartment() != null)
                .collect(Collectors.toMap(u -> u.getDepartment().getId(), u -> u, (a, b) -> a));

        Set<Long> studentsWithMarks = internalMarkRepository.findAll().stream()
                .map(InternalMark::getStudentId).collect(Collectors.toSet());
        studentsWithMarks.addAll(semesterMarkRepository.findAll().stream()
                .map(SemesterMark::getStudentId).collect(Collectors.toSet()));
        Set<Long> studentsWithAttendance = attendanceRepository.findAll().stream()
                .map(Attendance::getStudentId).collect(Collectors.toSet());

        int marksSeeded = 0;
        int attSeeded = 0;
        int domainsSeeded = 0;
        Random rnd = new Random(42L);

        for (User s : students) {
            StudentProfile prof = profiles.get(s.getId());
            Integer sem = prof != null && prof.getCurrentSemester() != null
                    ? prof.getCurrentSemester()
                    : (s.getAdmissionYear() != null
                    ? Math.max(1, Math.min(8, (Year.now().getValue() - s.getAdmissionYear()) * 2 - 1))
                    : 1);
            Long deptId = s.getDepartment() != null ? s.getDepartment().getId() : null;
            List<Subject> allDeptSubjects = deptId != null ? subjectsByDept.getOrDefault(deptId, List.of()) : List.of();
            List<Subject> deptSubjects = allDeptSubjects.stream()
                    .filter(sub -> sub.getSemester() == null || sub.getSemester().equals(sem) || allDeptSubjects.indexOf(sub) < 6)
                    .limit(6L)
                    .toList();
            User staff = deptId != null ? staffByDept.get(deptId) : null;

            if (!studentsWithMarks.contains(s.getId()) && !deptSubjects.isEmpty()) {
                for (Subject sub : deptSubjects) {
                    for (String ia : new String[]{"Internal 1", "Internal 2"}) {
                        internalMarkRepository.save(InternalMark.builder()
                                .student(s)
                                .subject(sub)
                                .semester(sem)
                                .assessment(ia)
                                .marks(BigDecimal.valueOf(15 + rnd.nextInt(34)))
                                .maxMarks(new BigDecimal("50"))
                                .updatedBy(staff)
                                .build());
                    }
                    semesterMarkRepository.save(SemesterMark.builder()
                            .student(s)
                            .subject(sub)
                            .semester(sem)
                            .marks(BigDecimal.valueOf(35 + rnd.nextInt(56)))
                            .maxMarks(new BigDecimal("100"))
                            .updatedBy(staff)
                            .build());
                    ++marksSeeded;
                }
            }

            if (!studentsWithAttendance.contains(s.getId()) && !deptSubjects.isEmpty()) {
                Subject sub = deptSubjects.get(0);
                LocalDate start = LocalDate.now().minusMonths(4L);
                String ay = start.getYear() + "-" + (start.getYear() + 1);
                int idx = 0;
                for (int d = 0; d < 60 && idx < 40; ++d) {
                    LocalDate date = start.plusDays(d);
                    if (date.getDayOfWeek().getValue() > 5 || date.isAfter(LocalDate.now().minusDays(1L))) {
                        continue;
                    }
                    Attendance.Status st = rnd.nextInt(100) < 8 ? Attendance.Status.ABSENT
                            : (rnd.nextInt(100) < 5 ? Attendance.Status.LATE : Attendance.Status.PRESENT);
                    attendanceRepository.save(Attendance.builder()
                            .student(s)
                            .subject(sub)
                            .sessionDate(date)
                            .semester(sem)
                            .academicYear(ay)
                            .period("P" + (1 + idx % 6))
                            .status(st)
                            .markedBy(staff)
                            .build());
                    ++idx;
                }
                ++attSeeded;
            }

            if (prof == null) {
                prof = StudentProfile.builder().user(s).userId(s.getId()).currentSemester(sem).build();
            }
            if (prof.getPrimaryDomain() == null) {
                int i = Math.floorMod(s.getId().intValue(), DOMAINS.length);
                prof.setPrimaryDomain(DOMAINS[i]);
                prof.setSecondaryDomain(SECONDARY[Math.floorMod(i + 1, SECONDARY.length)]);
                prof.setThirdDomain(SECONDARY[Math.floorMod(i + 3, SECONDARY.length)]);
                studentProfileRepository.save(prof);
                ++domainsSeeded;
            }
        }
        log.info("Demo seed complete: {} students got marks, {} got attendance, {} got domains",
                marksSeeded, attSeeded, domainsSeeded);
    }
}
