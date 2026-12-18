package com.campusone.service;

import com.campusone.dto.AnnouncementDto;
import com.campusone.dto.AssistantResponse;
import com.campusone.dto.AttendanceSummaryDto;
import com.campusone.dto.CampusEventDto;
import com.campusone.dto.StudentProfileDto;
import com.campusone.dto.StudyMaterialDto;
import com.campusone.dto.SubjectMarksDto;
import com.campusone.dto.TimetableEntryDto;
import com.campusone.entity.AccountStatus;
import com.campusone.entity.Arrear;
import com.campusone.entity.Department;
import com.campusone.entity.HackathonAchievement;
import com.campusone.entity.InternalMark;
import com.campusone.entity.Role;
import com.campusone.entity.SemesterMark;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.Subject;
import com.campusone.entity.User;
import com.campusone.repository.ArrearRepository;
import com.campusone.repository.AttendanceRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.InternalMarkRepository;
import com.campusone.repository.SemesterMarkRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RagAssistantService {
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "is", "are", "was", "were", "a", "an", "and", "or", "for", "of", "in", "on", "to",
            "with", "me", "my", "i", "you", "your", "show", "tell", "give", "find", "what", "which",
            "who", "how", "many", "much", "about", "all", "can", "please", "do", "does", "did", "have",
            "has", "had", "be", "been", "this", "that", "from", "by", "at", "as", "it", "its");

    private final boolean geminiEnabled;
    private final String geminiApiKey;
    private final String geminiModel;
    private final String embeddingModel;
    private final boolean ragEmbeddings;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();

    private final AcademicService academicService;
    private final ContentService contentService;
    private final TimetableService timetableService;
    private final StudentProfileService studentProfileService;
    private final StaffScopeService staffScopeService;
    private final CollegeReportService collegeReportService;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final StudentProfileRepository profileRepository;
    private final StudentSkillRepository skillRepository;
    private final HackathonRepository hackathonRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final SemesterMarkRepository semesterMarkRepository;
    private final AttendanceRepository attendanceRepository;
    private final ArrearRepository arrearRepository;

    public RagAssistantService(
            @Value("${app.gemini.enabled:false}") boolean geminiEnabled,
            @Value("${app.gemini.api-key:}") String geminiApiKey,
            @Value("${app.gemini.model:gemini-2.0-flash}") String geminiModel,
            @Value("${app.gemini.embedding-model:text-embedding-004}") String embeddingModel,
            @Value("${app.gemini.rag-embeddings:false}") boolean ragEmbeddings,
            AcademicService academicService,
            ContentService contentService,
            TimetableService timetableService,
            StudentProfileService studentProfileService,
            StaffScopeService staffScopeService,
            CollegeReportService collegeReportService,
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            SubjectRepository subjectRepository,
            StudentProfileRepository profileRepository,
            StudentSkillRepository skillRepository,
            HackathonRepository hackathonRepository,
            InternalMarkRepository internalMarkRepository,
            SemesterMarkRepository semesterMarkRepository,
            AttendanceRepository attendanceRepository,
            ArrearRepository arrearRepository) {
        this.geminiEnabled = geminiEnabled;
        this.geminiApiKey = geminiApiKey;
        this.geminiModel = geminiModel;
        this.embeddingModel = embeddingModel;
        this.ragEmbeddings = ragEmbeddings;
        this.academicService = academicService;
        this.contentService = contentService;
        this.timetableService = timetableService;
        this.studentProfileService = studentProfileService;
        this.staffScopeService = staffScopeService;
        this.collegeReportService = collegeReportService;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.subjectRepository = subjectRepository;
        this.profileRepository = profileRepository;
        this.skillRepository = skillRepository;
        this.hackathonRepository = hackathonRepository;
        this.internalMarkRepository = internalMarkRepository;
        this.semesterMarkRepository = semesterMarkRepository;
        this.attendanceRepository = attendanceRepository;
        this.arrearRepository = arrearRepository;
    }

    public boolean isGeminiConfigured() {
        return this.geminiEnabled && this.geminiApiKey != null && !this.geminiApiKey.isBlank();
    }

    public record RagDocument(
            String id,
            String category,
            String title,
            String content,
            Map<String, Object> rowData,
            Set<String> tags) {
    }

    public AssistantResponse askStudent(User student, String question) {
        List<RagDocument> corpus = this.buildStudentCorpus(student);
        String policy = "You are CampusOne AI Mentor helping student '" + student.getName() + "' ("
                + student.getEmail() + ") at Sri Eshwar College of Engineering. "
                + "You MUST strictly use ONLY facts about this student from <retrieved_context>. "
                + "For general study, career, coding, or academic advice questions, combine retrieved student facts with helpful educational guidance.";
        return this.runRagPipeline(question, corpus, policy, "STUDENT_RAG");
    }

    public AssistantResponse askStaff(User staff, String question) {
        List<RagDocument> corpus = this.buildStaffCorpus(staff);
        String deptCode = staff.scopeDepartment() != null ? staff.scopeDepartment().getCode() : "Unassigned";
        String policy = "You are CampusOne AI Faculty Assistant helping " + staff.getRole().name()
                + " '" + staff.getName() + "' (department scope: " + deptCode + ") at Sri Eshwar College of Engineering. "
                + "Only cite students, marks, attendance, arrears, placement profiles, and schedules present in <retrieved_context>. "
                + "Respect department scope strictly and summarize actionable insights or matching student tables clearly.";
        return this.runRagPipeline(question, corpus, policy, "STAFF_RAG");
    }

    public AssistantResponse askAdmin(String question) {
        List<RagDocument> corpus = this.buildAdminCorpus();
        String policy = "You are CampusOne AI Executive Assistant helping the College Administrator at Sri Eshwar College of Engineering. "
                + "Answer any college-wide analytics, comparison, department, staff, student, academic, or placement question using the grounded <retrieved_context> documents.";
        return this.runRagPipeline(question, corpus, policy, "ADMIN_RAG");
    }

    private AssistantResponse runRagPipeline(String question, List<RagDocument> corpus, String rolePolicy, String defaultIntent) {
        String cleanQ = question == null ? "" : question.trim();
        if (cleanQ.isBlank()) {
            return AssistantResponse.builder()
                    .answer("Please enter a question so I can look it up for you.")
                    .intent(defaultIntent)
                    .build();
        }
        List<RagDocument> topDocs = this.retrieveTopK(cleanQ, corpus, 12);
        if (this.isGeminiConfigured()) {
            StringBuilder errNote = new StringBuilder();
            AssistantResponse geminiResp = this.generateWithGemini(cleanQ, topDocs, rolePolicy, defaultIntent, errNote);
            if (geminiResp != null) {
                return geminiResp;
            }
            return this.synthesizeGroundedFallback(cleanQ, topDocs, defaultIntent, errNote.toString());
        }
        return this.synthesizeGroundedFallback(cleanQ, topDocs, defaultIntent, "");
    }

    private List<RagDocument> buildStudentCorpus(User student) {
        List<RagDocument> docs = new ArrayList<>();
        CompletableFuture<StudentProfileDto> fProfile = CompletableFuture.supplyAsync(() -> this.studentProfileService.getProfile(student));
        CompletableFuture<Double> fAttPct = CompletableFuture.supplyAsync(() -> this.academicService.attendancePct(student));
        CompletableFuture<List<AttendanceSummaryDto>> fAttSum = CompletableFuture.supplyAsync(() -> this.academicService.attendanceSummary(student));
        CompletableFuture<List<SubjectMarksDto>> fMarks = CompletableFuture.supplyAsync(() -> this.academicService.marksForSemester(student, null));
        CompletableFuture<Long> fArrears = CompletableFuture.supplyAsync(() -> this.academicService.arrearCount(student));
        CompletableFuture<List<CampusEventDto>> fEvents = CompletableFuture.supplyAsync(() -> this.contentService.upcomingEvents(student));

        StudentProfileDto profile = fProfile.join();
        Integer sem = profile.getCurrentSemester();
        CompletableFuture<List<TimetableEntryDto>> fTt = CompletableFuture.supplyAsync(() -> this.timetableService.forStudentOrStaff(student, sem));
        CompletableFuture<List<AnnouncementDto>> fAnns = CompletableFuture.supplyAsync(() -> this.contentService.visibleAnnouncements(student, sem));
        CompletableFuture<List<StudyMaterialDto>> fMats = CompletableFuture.supplyAsync(() -> this.contentService.visibleMaterials(student, sem));

        StringBuilder pText = new StringBuilder();
        pText.append("Student: ").append(student.getName())
                .append(", Email: ").append(student.getEmail())
                .append(", Department: ").append(profile.getDepartmentCode()).append(" (").append(profile.getDepartmentName()).append(")")
                .append(", Admission Year: ").append(student.getAdmissionYear())
                .append(", Semester: ").append(sem)
                .append(", Register Number: ").append(profile.getRegisterNumber())
                .append(", Primary Domain: ").append(profile.getPrimaryDomain())
                .append(", Secondary Domain: ").append(profile.getSecondaryDomain())
                .append(", Third Domain: ").append(profile.getThirdDomain())
                .append(", Skills: ").append(profile.getSkills().isEmpty() ? "None" : String.join(", ", profile.getSkills()))
                .append(", Resume Uploaded: ").append(profile.isResumeAvailable() ? "Yes (" + profile.getResumeFileName() + ")" : "No");
        if (profile.getCoding() != null) {
            pText.append(", LeetCode: ").append(profile.getCoding().getLeetcodeUsername())
                    .append(" (Solved: ").append(profile.getCoding().getLeetcodeSolved()).append(")")
                    .append(", SkillRack: ").append(profile.getCoding().getSkillrackUsername());
        }
        docs.add(new RagDocument("student-profile", "PROFILE", "My Student Profile", pText.toString(), null,
                Set.of("profile", "domain", "skills", "resume", "leetcode", "skillrack", "coding", "department", "semester")));

        double attPct = fAttPct.join();
        List<AttendanceSummaryDto> attSummaries = fAttSum.join();
        String attText = (attPct < 0 ? "No attendance recorded yet." : "Overall attendance: " + attPct + "%. ")
                + attSummaries.stream()
                        .map(a -> "Sem " + a.getSemester() + " (" + a.getAcademicYear() + "): "
                                + a.getPresentDays() + "/" + a.getTotalDays() + " = " + a.getPercentage() + "%")
                        .collect(Collectors.joining("; "));
        docs.add(new RagDocument("student-attendance", "ATTENDANCE", "My Attendance Summary", attText,
                attPct >= 0 ? Map.of("overallAttendancePct", attPct) : null,
                Set.of("attendance", "present", "absent", "percentage", "75")));

        List<SubjectMarksDto> marks = fMarks.join();
        for (SubjectMarksDto m : marks) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("subject", m.getSubjectCode() + " - " + m.getSubjectName());
            row.put("semester", m.getSemester());
            row.put("internalPct", m.getInternalPercentage() != null ? m.getInternalPercentage() + "%" : "—");
            row.put("semesterExam", m.getSemesterExam() != null ? m.getSemesterExam().getMarks() + "/" + m.getSemesterExam().getMaxMarks() : "—");
            row.put("status", m.getStatus());
            String mText = "Subject " + m.getSubjectCode() + " " + m.getSubjectName() + " (Sem " + m.getSemester()
                    + "): Internal % = " + (m.getInternalPercentage() != null ? m.getInternalPercentage() + "%" : "N/A")
                    + ", Semester Exam = " + row.get("semesterExam")
                    + ", Status = " + m.getStatus()
                    + ", Arrear = " + m.isHasArrear();
            docs.add(new RagDocument("mark-" + m.getSubjectId(), "MARKS", m.getSubjectCode() + " Marks", mText, row,
                    Set.of("marks", "score", "grade", "internal", "semester", "arrear", "subject", "performance", m.getSubjectCode().toLowerCase(Locale.ROOT))));
        }

        long arrears = fArrears.join();
        docs.add(new RagDocument("student-arrears", "ARREARS", "Active Arrears Count",
                "Active arrears count: " + arrears + ".", Map.of("activeArrears", arrears),
                Set.of("arrear", "arrears", "backlog", "fail")));

        if (profile.getHackathons() != null && !profile.getHackathons().isEmpty()) {
            String hackText = profile.getHackathons().stream()
                    .map(h -> h.getName() + " (" + h.getYear() + ", " + h.getAchievementType() + ", Project: " + h.getProjectTitle() + ")")
                    .collect(Collectors.joining("; "));
            docs.add(new RagDocument("student-hackathons", "HACKATHONS", "My Hackathons", hackText, null,
                    Set.of("hackathon", "hackathons", "project", "achievement", "winner")));
        }

        List<TimetableEntryDto> tt = fTt.join();
        if (!tt.isEmpty()) {
            String ttText = tt.stream()
                    .map(e -> e.getDayOfWeek() + " " + e.getStartTime() + "-" + e.getEndTime() + " "
                            + e.getSubjectCode() + " " + e.getSubjectName()
                            + (e.getClassroom() != null ? " Room " + e.getClassroom() : "")
                            + (e.getFacultyName() != null ? " by " + e.getFacultyName() : ""))
                    .collect(Collectors.joining("; "));
            docs.add(new RagDocument("student-timetable", "TIMETABLE", "My Weekly Timetable", ttText, null,
                    Set.of("timetable", "schedule", "class", "classes", "today", "period", "faculty", "room")));
        }

        List<AnnouncementDto> anns = fAnns.join();
        for (int i = 0; i < Math.min(anns.size(), 15); i++) {
            AnnouncementDto a = anns.get(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("title", a.getTitle());
            row.put("priority", a.getPriority());
            row.put("department", a.getDepartmentName());
            docs.add(new RagDocument("ann-" + a.getId(), "ANNOUNCEMENT", a.getTitle(),
                    "Announcement [" + a.getPriority() + "] (" + a.getDepartmentName() + "): " + a.getTitle() + " - " + a.getDescription(),
                    row, Set.of("announcement", "notice", "news", "circular", "schedule", "exam")));
        }

        List<StudyMaterialDto> mats = fMats.join();
        for (int i = 0; i < Math.min(mats.size(), 15); i++) {
            StudyMaterialDto m = mats.get(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("title", m.getTitle());
            row.put("subject", m.getSubjectCode() != null ? m.getSubjectCode() : "General");
            row.put("faculty", m.getUploadedByName());
            docs.add(new RagDocument("mat-" + m.getId(), "MATERIAL", m.getTitle(),
                    "Study Material (" + row.get("subject") + "): " + m.getTitle() + " - " + m.getDescription() + " uploaded by " + m.getUploadedByName(),
                    row, Set.of("material", "materials", "notes", "pdf", "ppt", "study", "syllabus")));
        }

        List<CampusEventDto> events = fEvents.join();
        for (int i = 0; i < Math.min(events.size(), 15); i++) {
            CampusEventDto ev = events.get(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("event", ev.getTitle());
            row.put("date", ev.getEventDate() != null ? ev.getEventDate().toString() : "");
            row.put("venue", ev.getVenue());
            docs.add(new RagDocument("evt-" + ev.getId(), "EVENT", ev.getTitle(),
                    "Campus Event: " + ev.getTitle() + " on " + ev.getEventDate() + " at " + ev.getVenue() + " - " + ev.getDescription(),
                    row, Set.of("event", "events", "upcoming", "fest", "workshop", "hackathon", "seminar")));
        }

        docs.add(new RagDocument("sece-guide", "GUIDE", "Sri Eshwar College Policy & Career Guide",
                "Sri Eshwar College of Engineering (SECE) minimum attendance requirement is 75%. Pass mark for semester exam is 40%. CampusOne tracks internal marks, semester marks, arrears, timetable, study materials, domains, LeetCode/SkillRack coding stats, hackathons, and resumes for placement readiness.",
                null, Set.of("policy", "75", "pass", "minimum", "college", "sece", "placement", "eligibility")));

        return docs;
    }

    private List<RagDocument> buildStaffCorpus(User staff) {
        List<RagDocument> docs = new ArrayList<>();
        Department dept = staff.scopeDepartment();
        String deptCode = dept != null ? dept.getCode() : "";
        String deptName = dept != null ? dept.getName() : "All Authorized";

        CompletableFuture<List<User>> fScoped = CompletableFuture.supplyAsync(() -> this.staffScopeService.scopedStudents(staff));
        CompletableFuture<List<StudentProfile>> fProfiles = CompletableFuture.supplyAsync(this.profileRepository::findAll);
        CompletableFuture<List<StudentSkill>> fSkills = CompletableFuture.supplyAsync(this.skillRepository::findAll);
        CompletableFuture<List<HackathonAchievement>> fHacks = CompletableFuture.supplyAsync(this.hackathonRepository::findAll);
        CompletableFuture<List<InternalMark>> fIms = CompletableFuture.supplyAsync(this.internalMarkRepository::findAll);
        CompletableFuture<List<SemesterMark>> fSms = CompletableFuture.supplyAsync(this.semesterMarkRepository::findAll);
        CompletableFuture<List<Arrear>> fArrs = CompletableFuture.supplyAsync(this.arrearRepository::findAll);
        CompletableFuture<List<com.campusone.entity.Attendance>> fAtts = CompletableFuture.supplyAsync(this.attendanceRepository::findAll);

        List<User> scoped = fScoped.join();
        Map<Long, StudentProfile> profileMap = fProfiles.join().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));
        Map<Long, List<String>> skillMap = fSkills.join().stream()
                .filter(s -> s.getStudentId() != null)
                .collect(Collectors.groupingBy(StudentSkill::getStudentId,
                        Collectors.mapping(StudentSkill::getSkill, Collectors.toList())));
        Map<Long, Long> hackCounts = fHacks.join().stream()
                .filter(h -> h.getStudentId() != null)
                .collect(Collectors.groupingBy(HackathonAchievement::getStudentId, Collectors.counting()));
        Map<Long, List<InternalMark>> imMap = fIms.join().stream()
                .filter(m -> m.getStudentId() != null)
                .collect(Collectors.groupingBy(InternalMark::getStudentId));
        Map<Long, List<SemesterMark>> smMap = fSms.join().stream()
                .filter(m -> m.getStudentId() != null)
                .collect(Collectors.groupingBy(SemesterMark::getStudentId));
        Map<Long, Long> arrearMap = fArrs.join().stream()
                .filter(a -> a.getStudentId() != null && a.getStatus() == Arrear.Status.ACTIVE)
                .collect(Collectors.groupingBy(Arrear::getStudentId, Collectors.counting()));

        Map<Long, double[]> attMap = new HashMap<>();
        fAtts.join().forEach(a -> {
            if (a.getStudentId() == null) return;
            double[] counts = attMap.computeIfAbsent(a.getStudentId(), k -> new double[2]);
            counts[1] += 1;
            if (a.getStatus() != com.campusone.entity.Attendance.Status.ABSENT) {
                counts[0] += 1;
            }
        });

        docs.add(new RagDocument("staff-scope", "SCOPE", "Authorized Department Summary",
                "Department scope: " + deptCode + " (" + deptName + "). Total scoped active students: " + scoped.size() + ".",
                Map.of("department", deptCode, "totalStudents", scoped.size()),
                Set.of("department", "scope", "overview", "summary", "students", "count")));

        for (User u : scoped) {
            StudentProfile p = profileMap.get(u.getId());
            List<String> skills = skillMap.getOrDefault(u.getId(), List.of());
            long hacks = hackCounts.getOrDefault(u.getId(), 0L);
            long arrears = arrearMap.getOrDefault(u.getId(), 0L);
            List<InternalMark> ims = imMap.getOrDefault(u.getId(), List.of());
            Double avgInternal = ims.isEmpty() ? null
                    : Math.round(ims.stream()
                            .filter(m -> m.getMarks() != null && m.getMaxMarks() != null && m.getMaxMarks().signum() > 0)
                            .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                            .average().orElse(0.0) * 10.0) / 10.0;
            List<SemesterMark> sms = smMap.getOrDefault(u.getId(), List.of());
            Double avgSem = sms.isEmpty() ? null
                    : Math.round(sms.stream()
                            .filter(m -> m.getMarks() != null && m.getMaxMarks() != null && m.getMaxMarks().signum() > 0)
                            .mapToDouble(m -> m.getMarks().doubleValue() / m.getMaxMarks().doubleValue() * 100.0)
                            .average().orElse(0.0) * 10.0) / 10.0;
            double[] ac = attMap.get(u.getId());
            Double attPct = (ac != null && ac[1] > 0) ? Math.round(ac[0] * 1000.0 / ac[1]) / 10.0 : null;

            String stuDept = u.getDepartment() != null ? u.getDepartment().getCode() : "";
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("student", u.getName());
            row.put("email", u.getEmail());
            row.put("department", stuDept);
            row.put("attendancePct", attPct != null ? attPct : "—");
            row.put("avgInternalPct", avgInternal != null ? avgInternal : "—");
            row.put("arrears", arrears);
            row.put("primaryDomain", p != null ? p.getPrimaryDomain() : null);
            row.put("skills", String.join(", ", skills));
            row.put("resume", p != null && p.getResumePath() != null ? "Yes" : "No");

            String text = "Student: " + u.getName() + " (" + u.getEmail() + "), Dept: " + stuDept
                    + ", Batch: " + u.getAdmissionYear()
                    + ", Attendance%: " + (attPct != null ? attPct : "N/A")
                    + ", AvgInternal%: " + (avgInternal != null ? avgInternal : "N/A")
                    + ", AvgSemester%: " + (avgSem != null ? avgSem : "N/A")
                    + ", ActiveArrears: " + arrears
                    + ", PrimaryDomain: " + (p != null ? p.getPrimaryDomain() : "N/A")
                    + ", SecondaryDomain: " + (p != null ? p.getSecondaryDomain() : "N/A")
                    + ", Skills: " + (skills.isEmpty() ? "None" : String.join(", ", skills))
                    + ", LeetCode: " + (p != null ? p.getLeetcodeUsername() : "N/A")
                    + ", Hackathons: " + hacks
                    + ", Resume: " + row.get("resume");

            Set<String> tags = new HashSet<>(Set.of("student", "students", "attendance", "marks", "arrears", "domain", "placement", "resume", "skill", "skills"));
            if (!stuDept.isBlank()) tags.add(stuDept.toLowerCase(Locale.ROOT));
            if (arrears > 0) tags.add("arrear");
            if (attPct != null && attPct < 75.0) tags.add("below");
            docs.add(new RagDocument("stu-" + u.getId(), "STUDENT_RECORD", u.getName(), text, row, tags));
        }

        if (dept != null) {
            List<Subject> subs = this.subjectRepository.findByDepartmentId(dept.getId());
            if (!subs.isEmpty()) {
                String subText = subs.stream()
                        .map(s -> s.getCode() + " " + s.getName() + " (Sem " + s.getSemester() + ")")
                        .collect(Collectors.joining("; "));
                docs.add(new RagDocument("dept-subjects", "SUBJECTS", deptCode + " Subjects", subText, null,
                        Set.of("subject", "subjects", "semester", "curriculum", "course")));
            }
        }

        for (AnnouncementDto a : this.contentService.visibleAnnouncements(staff, null).stream().limit(10L).toList()) {
            docs.add(new RagDocument("ann-" + a.getId(), "ANNOUNCEMENT", a.getTitle(),
                    "Announcement [" + a.getPriority() + "]: " + a.getTitle() + " - " + a.getDescription(), null,
                    Set.of("announcement", "announcements", "notice")));
        }
        for (CampusEventDto ev : this.contentService.upcomingEvents(staff).stream().limit(10L).toList()) {
            docs.add(new RagDocument("evt-" + ev.getId(), "EVENT", ev.getTitle(),
                    "Upcoming Event: " + ev.getTitle() + " on " + ev.getEventDate() + " at " + ev.getVenue() + " - " + ev.getDescription(), null,
                    Set.of("event", "events", "upcoming")));
        }
        return docs;
    }

    @SuppressWarnings("unchecked")
    private List<RagDocument> buildAdminCorpus() {
        List<RagDocument> docs = new ArrayList<>();
        Map<String, Object> report = this.collegeReportService.report(null, null, null, null);
        Map<String, Object> summary = (Map<String, Object>) report.get("summary");
        Map<String, Object> stuPerf = (Map<String, Object>) report.get("studentPerformance");
        Map<String, Object> staffPerf = (Map<String, Object>) report.get("staffPerformance");
        Map<String, Object> readiness = (Map<String, Object>) report.get("readiness");
        List<Map<String, Object>> deptRows = (List<Map<String, Object>>) report.get("departments");

        String totalStudents = String.valueOf(summary != null ? summary.getOrDefault("totalStudents", 0) : 0);
        String totalStaff = String.valueOf(summary != null ? summary.getOrDefault("totalStaff", 0) : 0);
        String totalDepts = String.valueOf(summary != null ? summary.getOrDefault("totalDepartments", 0) : 0);
        String resumesUp = String.valueOf(summary != null ? summary.getOrDefault("resumesUploaded", 0) : 0);
        String resumePct = readiness != null && readiness.get("resumePct") != null ? String.valueOf(readiness.get("resumePct")) : "0";
        String skillPct = readiness != null && readiness.get("skillProfilePct") != null ? String.valueOf(readiness.get("skillProfilePct")) : "0";
        String codingPct = readiness != null && readiness.get("codingProfilePct") != null ? String.valueOf(readiness.get("codingProfilePct")) : "0";
        String avgScore = stuPerf != null && stuPerf.get("averageScorePct") != null ? stuPerf.get("averageScorePct") + "%" : "no data yet";
        String passRate = stuPerf != null && stuPerf.get("passPct") != null ? stuPerf.get("passPct") + "%" : "no data yet";

        docs.add(new RagDocument("college-summary", "SUMMARY", "College Overview Summary",
                "CampusOne tracks " + totalStudents + " active student(s) and " + totalStaff
                        + " active staff across " + totalDepts + " departments. Average score is " + avgScore
                        + " and pass rate is " + passRate + ". Resumes uploaded: " + resumesUp + " (" + resumePct
                        + "%), skill profiles: " + skillPct + "%, coding profiles: " + codingPct + "%.",
                summary, Set.of("college", "summary", "overview", "total", "students", "staff", "resumes", "placement")));

        if (deptRows != null) {
            for (Map<String, Object> d : deptRows) {
                String code = String.valueOf(d.get("code"));
                String scoreStr = d.get("avgScorePct") != null ? d.get("avgScorePct") + "%" : "no data";
                String passStr = d.get("passPct") != null ? d.get("passPct") + "%" : "no data";
                String attStr = d.get("avgAttendancePct") != null ? d.get("avgAttendancePct") + "%" : "no data";
                String resStr = d.get("resumePct") != null ? d.get("resumePct") + "%" : "no data";
                docs.add(new RagDocument("dept-" + code, "DEPARTMENT", code + " Department Stats",
                        code + " (" + d.get("name") + "): " + d.get("students") + " student(s), "
                                + d.get("staff") + " staff, avg score " + scoreStr + ", pass rate " + passStr
                                + ", avg attendance " + attStr + ", active arrears " + d.get("activeArrears")
                                + ", resumes " + resStr + ".",
                        d, Set.of("department", "departments", "compare", "comparison", "marks", "attendance", "arrear", code.toLowerCase(Locale.ROOT))));
            }
        }

        if (stuPerf != null) {
            docs.add(new RagDocument("college-performance", "PERFORMANCE", "College Student Performance & Support",
                    "College-wide average score is " + avgScore + ", pass rate is " + passRate
                            + ". Active arrears count: " + stuPerf.get("activeArrears")
                            + ", students below 75% attendance: " + stuPerf.get("attendanceBelow75")
                            + ", students needing academic support: " + stuPerf.get("supportCount") + ".",
                    null, Set.of("performance", "top", "highest", "support", "weak", "at risk", "attendance", "arrears", "semester")));
        }

        List<User> activeStudents = this.userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT && u.getAccountStatus() == AccountStatus.ACTIVE)
                .toList();
        Map<Long, StudentProfile> profileMap = this.profileRepository.findAll().stream()
                .filter(p -> p.getUserId() != null)
                .collect(Collectors.toMap(StudentProfile::getUserId, p -> p, (a, b) -> a));
        Map<Long, List<String>> skillMap = this.skillRepository.findAll().stream()
                .filter(s -> s.getStudentId() != null)
                .collect(Collectors.groupingBy(StudentSkill::getStudentId,
                        Collectors.mapping(StudentSkill::getSkill, Collectors.toList())));

        for (User u : activeStudents.stream().limit(120L).toList()) {
            StudentProfile p = profileMap.get(u.getId());
            List<String> skills = skillMap.getOrDefault(u.getId(), List.of());
            String deptCode = u.getDepartment() != null ? u.getDepartment().getCode() : "";
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("student", u.getName());
            row.put("email", u.getEmail());
            row.put("department", deptCode);
            row.put("admissionYear", u.getAdmissionYear());
            row.put("primaryDomain", p != null ? p.getPrimaryDomain() : null);
            row.put("skills", String.join(", ", skills));
            row.put("resume", p != null && p.getResumePath() != null ? "Yes" : "No");
            docs.add(new RagDocument("adm-stu-" + u.getId(), "STUDENT", u.getName(),
                    "Student " + u.getName() + " (" + u.getEmail() + "), Dept: " + deptCode
                            + ", Batch: " + u.getAdmissionYear()
                            + ", PrimaryDomain: " + (p != null ? p.getPrimaryDomain() : "N/A")
                            + ", Skills: " + String.join(", ", skills)
                            + ", LeetCode: " + (p != null ? p.getLeetcodeUsername() : "N/A")
                            + ", Resume: " + row.get("resume"),
                    row, Set.of("student", "students", "domain", "skill", "placement", "resume", deptCode.toLowerCase(Locale.ROOT))));
        }

        for (AnnouncementDto a : this.contentService.allAnnouncements().stream().limit(10L).toList()) {
            docs.add(new RagDocument("adm-ann-" + a.getId(), "ANNOUNCEMENT", a.getTitle(),
                    "Announcement [" + a.getPriority() + "] (" + a.getDepartmentName() + "): " + a.getTitle() + " - " + a.getDescription(),
                    null, Set.of("announcement", "announcements", "notice")));
        }
        for (CampusEventDto ev : this.contentService.allUpcoming().stream().limit(10L).toList()) {
            docs.add(new RagDocument("adm-evt-" + ev.getId(), "EVENT", ev.getTitle(),
                    "Upcoming Event: " + ev.getTitle() + " on " + ev.getEventDate() + " at " + ev.getVenue() + " - " + ev.getDescription(),
                    null, Set.of("event", "events", "upcoming")));
        }
        return docs;
    }

    private List<RagDocument> retrieveTopK(String question, List<RagDocument> corpus, int k) {
        if (corpus.isEmpty()) {
            return List.of();
        }
        List<String> qTokens = tokenize(question);
        Map<String, Integer> docFreq = new HashMap<>();
        List<List<String>> docTokens = new ArrayList<>(corpus.size());
        for (RagDocument doc : corpus) {
            List<String> tokens = tokenize(doc.title() + " " + doc.category() + " " + doc.content());
            docTokens.add(tokens);
            for (String unique : new HashSet<>(tokens)) {
                docFreq.merge(unique, 1, Integer::sum);
            }
        }
        double avgLen = docTokens.stream().mapToInt(List::size).average().orElse(10.0);
        int nDocs = corpus.size();

        record ScoredDoc(RagDocument doc, double score, int idx) {}
        List<ScoredDoc> scored = new ArrayList<>(nDocs);
        for (int i = 0; i < nDocs; i++) {
            RagDocument doc = corpus.get(i);
            List<String> tokens = docTokens.get(i);
            Map<String, Integer> tf = new HashMap<>();
            for (String t : tokens) {
                tf.merge(t, 1, Integer::sum);
            }
            double bm25 = 0.0;
            double k1 = 1.5;
            double b = 0.75;
            for (String qt : qTokens) {
                int f = tf.getOrDefault(qt, 0);
                if (f > 0) {
                    int df = docFreq.getOrDefault(qt, 1);
                    double idf = Math.log(1.0 + (nDocs - df + 0.5) / (df + 0.5));
                    bm25 += idf * (f * (k1 + 1.0)) / (f + k1 * (1.0 - b + b * tokens.size() / Math.max(avgLen, 1.0)));
                }
                if (doc.tags().contains(qt)) {
                    bm25 += 2.0;
                }
            }
            if ("SUMMARY".equals(doc.category()) || "SCOPE".equals(doc.category()) || "PROFILE".equals(doc.category())) {
                bm25 += 0.35;
            }
            scored.add(new ScoredDoc(doc, bm25, i));
        }
        scored.sort(Comparator.comparingDouble(ScoredDoc::score).reversed());

        List<RagDocument> candidates = scored.stream()
                .limit(Math.max(k * 2L, 20L))
                .map(ScoredDoc::doc)
                .collect(Collectors.toList());

        if (this.ragEmbeddings && this.isGeminiConfigured() && candidates.size() > 1) {
            try {
                double[] qVec = this.embedText(question);
                if (qVec != null) {
                    Map<String, Double> blended = new HashMap<>();
                    for (int i = 0; i < candidates.size(); i++) {
                        RagDocument d = candidates.get(i);
                        double[] dVec = this.embedText(d.title() + ": " + d.content());
                        double cos = dVec != null ? cosineSimilarity(qVec, dVec) : 0.0;
                        double bmScore = scored.get(i).score();
                        blended.put(d.id(), bmScore + cos * 5.0);
                    }
                    candidates.sort((a, b) -> Double.compare(blended.getOrDefault(b.id(), 0.0), blended.getOrDefault(a.id(), 0.0)));
                }
            } catch (Exception e) {
                log.debug("RAG embedding rerank skipped: {}", e.getMessage());
            }
        }
        return candidates.stream().limit(k).collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private AssistantResponse generateWithGemini(
            String question, List<RagDocument> retrieved, String rolePolicy, String defaultIntent, StringBuilder errOut) {
        try {
            StringBuilder ctx = new StringBuilder();
            for (int i = 0; i < retrieved.size(); i++) {
                RagDocument d = retrieved.get(i);
                ctx.append("[").append(i + 1).append("] (").append(d.category()).append(") ")
                        .append(d.title()).append(": ").append(d.content()).append("\n");
            }
            String prompt = rolePolicy + "\n\n"
                    + "<retrieved_context>\n" + ctx + "</retrieved_context>\n\n"
                    + "User Question: \"" + question.replace("\"", "'") + "\"\n\n"
                    + "Respond ONLY with a valid JSON object (no markdown fences) matching:\n"
                    + "{\n"
                    + "  \"answer\": \"Clear, direct, accurate answer grounded in the retrieved context (or helpful study/career guidance if it is a general educational question).\",\n"
                    + "  \"columns\": [\"optional column names if tabular data helps\", ...],\n"
                    + "  \"table\": [ {\"col\": \"val\"}, ... ]\n"
                    + "}\n"
                    + "If no table is needed, set \"columns\" and \"table\" to null or []. Never invent student data not present in <retrieved_context>.";

            Map<String, Object> bodyMap = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("temperature", 0.2, "responseMimeType", "application/json"));
            String body = this.objectMapper.writeValueAsString(bodyMap);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + this.geminiModel
                            + ":generateContent?key=" + this.geminiApiKey))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(25L))
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = this.httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                log.warn("Gemini RAG HTTP {}: {}", response.statusCode(), response.body());
                JsonNode errNode = this.objectMapper.readTree(response.body()).path("error");
                String msg = errNode.path("message").asText("HTTP " + response.statusCode());
                errOut.append("Gemini API error (HTTP ").append(response.statusCode()).append("): ").append(msg);
                return null;
            }
            JsonNode root = this.objectMapper.readTree(response.body());
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if (text.isBlank()) {
                return null;
            }
            String cleaned = text.replaceAll("^```(?:json)?|```$", "").trim();
            try {
                Map<String, Object> parsed = this.objectMapper.readValue(cleaned, Map.class);
                String answer = parsed.get("answer") != null ? String.valueOf(parsed.get("answer")) : cleaned;
                List<String> columns = parsed.get("columns") instanceof List<?> cList
                        ? cList.stream().map(String::valueOf).toList()
                        : null;
                List<Map<String, Object>> table = parsed.get("table") instanceof List<?> tList
                        ? tList.stream()
                                .filter(Map.class::isInstance)
                                .map(m -> (Map<String, Object>) m)
                                .toList()
                        : null;
                return AssistantResponse.builder()
                        .answer(answer)
                        .intent(defaultIntent + "_GEMINI")
                        .columns(columns != null && !columns.isEmpty() ? columns : null)
                        .table(table != null && !table.isEmpty() ? table : null)
                        .build();
            } catch (Exception jsonErr) {
                return AssistantResponse.builder()
                        .answer(cleaned)
                        .intent(defaultIntent + "_GEMINI")
                        .build();
            }
        } catch (Exception e) {
            log.warn("Gemini RAG generation failed, falling back to local grounded retrieval: {}", e.getMessage());
            return null;
        }
    }

    private AssistantResponse synthesizeGroundedFallback(
            String question, List<RagDocument> topDocs, String defaultIntent, String geminiErrNote) {
        if (topDocs.isEmpty()) {
            return AssistantResponse.builder()
                    .answer("No matching academic records were found in your authorized scope yet.")
                    .intent(defaultIntent)
                    .build();
        }
        String primaryCategory = topDocs.stream()
                .filter(d -> d.rowData() != null && !d.rowData().isEmpty())
                .map(RagDocument::category)
                .findFirst()
                .orElse(null);

        StringBuilder sb = new StringBuilder();
        List<Map<String, Object>> rows = new ArrayList<>();
        int shown = 0;
        for (RagDocument d : topDocs) {
            if (shown < 4) {
                sb.append("• ").append(d.title()).append(": ").append(d.content()).append("\n");
                shown++;
            }
            if (primaryCategory != null && primaryCategory.equals(d.category())
                    && d.rowData() != null && !d.rowData().isEmpty()) {
                rows.add(d.rowData());
            }
        }
        if (geminiErrNote != null && !geminiErrNote.isBlank()) {
            sb.append("\n[Note: Showing live MongoDB RAG records because ").append(geminiErrNote).append("]");
        }
        List<String> cols = rows.isEmpty() ? null : new ArrayList<>(rows.get(0).keySet());
        return AssistantResponse.builder()
                .answer(sb.toString().trim())
                .intent(defaultIntent)
                .columns(cols)
                .table(rows.isEmpty() ? null : rows)
                .build();
    }

    private double[] embedText(String text) throws Exception {
        String payload = this.objectMapper.writeValueAsString(Map.of(
                "model", "models/" + this.embeddingModel,
                "content", Map.of("parts", List.of(Map.of("text", text)))));
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                        + this.embeddingModel + ":embedContent?key=" + this.geminiApiKey))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(10L))
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        HttpResponse<String> resp = this.httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            return null;
        }
        JsonNode values = this.objectMapper.readTree(resp.body()).path("embedding").path("values");
        if (!values.isArray() || values.isEmpty()) {
            return null;
        }
        double[] vec = new double[values.size()];
        for (int i = 0; i < values.size(); i++) {
            vec[i] = values.get(i).asDouble();
        }
        return vec;
    }

    private static double cosineSimilarity(double[] a, double[] b) {
        int len = Math.min(a.length, b.length);
        double dot = 0.0, na = 0.0, nb = 0.0;
        for (int i = 0; i < len; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return (na == 0.0 || nb == 0.0) ? 0.0 : dot / (Math.sqrt(na) * Math.sqrt(nb));
    }

    private static List<String> tokenize(String text) {
        if (text == null) {
            return List.of();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 2 && !STOP_WORDS.contains(t))
                .collect(Collectors.toList());
    }
}
