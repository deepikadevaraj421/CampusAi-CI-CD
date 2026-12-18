package com.campusone.service;

import com.campusone.dto.CodingProfileDto;
import com.campusone.dto.HackathonDto;
import com.campusone.dto.HackathonRequest;
import com.campusone.dto.StudentProfileDto;
import com.campusone.dto.StudentProfileUpdateRequest;
import com.campusone.entity.HackathonAchievement;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.StudentSkill;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.HackathonRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.StudentSkillRepository;
import com.campusone.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class StudentProfileService {
    private final StudentProfileRepository profileRepository;
    private final StudentSkillRepository skillRepository;
    private final HackathonRepository hackathonRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    private static final List<String> DOMAINS = List.of(
            "Artificial Intelligence & Machine Learning", "Cloud Computing", "DevOps",
            "Full Stack Development", "Data Science", "Data Analytics", "Cybersecurity",
            "Java Development", "Python Development", "Embedded Systems", "Other");

    public List<String> domainOptions() {
        return DOMAINS;
    }

    public StudentProfileDto getProfile(User student) {
        StudentProfile p = profileRepository.findByUserId(student.getId()).orElse(null);
        return toDto(student, p);
    }

    public StudentProfileDto updateProfile(User student, StudentProfileUpdateRequest req) {
        User managed = userRepository.findById(student.getId()).orElse(student);
        StudentProfile p = profileRepository.findByUserId(student.getId())
                .orElseGet(() -> StudentProfile.builder().user(managed).userId(managed.getId()).build());
        if (req.getName() != null && !req.getName().isBlank()) {
            managed.setName(req.getName().trim());
            userRepository.save(managed);
            student.setName(managed.getName());
        }
        p.setPhone(req.getPhone());
        p.setRegisterNumber(req.getRegisterNumber());
        p.setDateOfBirth(req.getDateOfBirth());
        p.setAddress(req.getAddress());
        p.setCurrentSemester(req.getCurrentSemester());
        p.setPrimaryDomain(req.getPrimaryDomain());
        p.setSecondaryDomain(req.getSecondaryDomain());
        p.setThirdDomain(req.getThirdDomain());
        p.setLeetcodeUsername(req.getLeetcodeUsername());
        p.setLeetcodeUrl(req.getLeetcodeUrl());
        p.setLeetcodeRank(req.getLeetcodeRank());
        p.setLeetcodeSolved(req.getLeetcodeSolved());
        p.setSkillrackUsername(req.getSkillrackUsername());
        p.setSkillrackUrl(req.getSkillrackUrl());
        p.setSkillrackStats(req.getSkillrackStats());
        profileRepository.save(p);

        if (req.getSkills() != null) {
            skillRepository.deleteByStudentId(student.getId());
            req.getSkills().stream()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .distinct()
                    .forEach(s -> skillRepository.save(StudentSkill.builder()
                            .student(managed)
                            .studentId(managed.getId())
                            .skill(s)
                            .build()));
        }
        return getProfile(managed);
    }

    public String uploadResume(User student, MultipartFile file) {
        String path = fileStorageService.save(file, "resumes/" + student.getId(), Set.of(".pdf", ".doc", ".docx"), 0xA00000L);
        User managed = userRepository.findById(student.getId()).orElse(student);
        StudentProfile p = profileRepository.findByUserId(student.getId())
                .orElseGet(() -> StudentProfile.builder().user(managed).userId(managed.getId()).build());
        if (p.getResumePath() != null) {
            fileStorageService.delete(p.getResumePath());
        }
        p.setResumePath(path);
        p.setResumeFileName(file.getOriginalFilename());
        p.setResumeUploadedAt(Instant.now());
        profileRepository.save(p);
        return path;
    }

    public void deleteResume(User student) {
        StudentProfile p = profileRepository.findByUserId(student.getId()).orElse(null);
        if (p != null && p.getResumePath() != null) {
            fileStorageService.delete(p.getResumePath());
            p.setResumePath(null);
            p.setResumeFileName(null);
            p.setResumeUploadedAt(null);
            profileRepository.save(p);
        }
    }

    public String resumePath(User student) {
        return profileRepository.findByUserId(student.getId()).map(StudentProfile::getResumePath).orElse(null);
    }

    public HackathonDto addHackathon(User student, HackathonRequest req) {
        HackathonAchievement h = HackathonAchievement.builder()
                .student(student)
                .studentId(student.getId())
                .name(req.getName())
                .year(req.getYear())
                .projectTitle(req.getProjectTitle())
                .achievementType(HackathonAchievement.AchievementType.valueOf(req.getAchievementType()))
                .build();
        return toHackathonDto(hackathonRepository.save(h));
    }

    public void deleteHackathon(User student, Long id) {
        hackathonRepository.deleteByIdAndStudentId(id, student.getId());
    }

    public String uploadHackathonCertificate(User student, Long hackathonId, MultipartFile file) {
        HackathonAchievement h = hackathonRepository.findById(hackathonId)
                .filter(x -> x.getStudentId().equals(student.getId()))
                .orElseThrow(() -> ApiException.notFound("Hackathon record not found"));
        String path = fileStorageService.save(file, "certificates/" + student.getId());
        h.setCertificatePath(path);
        hackathonRepository.save(h);
        return path;
    }

    private StudentProfileDto toDto(User u, StudentProfile p) {
        List<String> skills = skillRepository.findByStudentId(u.getId()).stream()
                .map(StudentSkill::getSkill).collect(Collectors.toList());
        List<HackathonDto> hacks = hackathonRepository.findByStudentIdOrderByYearDesc(u.getId()).stream()
                .map(this::toHackathonDto).collect(Collectors.toList());
        StudentProfileDto.StudentProfileDtoBuilder b = StudentProfileDto.builder()
                .userId(u.getId())
                .name(u.getName())
                .email(u.getEmail())
                .departmentName(u.getDepartment() != null ? u.getDepartment().getName() : null)
                .departmentCode(u.getDepartment() != null ? u.getDepartment().getCode() : null)
                .admissionYear(u.getAdmissionYear())
                .skills(skills)
                .hackathons(hacks);
        if (p != null) {
            b.phone(p.getPhone())
                    .registerNumber(p.getRegisterNumber())
                    .dateOfBirth(p.getDateOfBirth())
                    .address(p.getAddress())
                    .currentSemester(p.getCurrentSemester())
                    .primaryDomain(p.getPrimaryDomain())
                    .secondaryDomain(p.getSecondaryDomain())
                    .thirdDomain(p.getThirdDomain())
                    .resumeFileName(p.getResumeFileName())
                    .resumeUploadedAt(p.getResumeUploadedAt())
                    .resumeAvailable(p.getResumePath() != null)
                    .coding(CodingProfileDto.builder()
                            .leetcodeUsername(p.getLeetcodeUsername())
                            .leetcodeUrl(p.getLeetcodeUrl())
                            .leetcodeRank(p.getLeetcodeRank())
                            .leetcodeSolved(p.getLeetcodeSolved())
                            .leetcodeVerified(p.isLeetcodeVerified())
                            .skillrackUsername(p.getSkillrackUsername())
                            .skillrackUrl(p.getSkillrackUrl())
                            .skillrackStats(p.getSkillrackStats())
                            .build());
        }
        return b.build();
    }

    private HackathonDto toHackathonDto(HackathonAchievement h) {
        return HackathonDto.builder()
                .id(h.getId())
                .name(h.getName())
                .year(h.getYear())
                .projectTitle(h.getProjectTitle())
                .achievementType(h.getAchievementType().name())
                .hasCertificate(h.getCertificatePath() != null)
                .build();
    }
}
