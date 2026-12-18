package com.campusone.service;

import com.campusone.dto.TimetableEntryDto;
import com.campusone.dto.TimetableEntryRequest;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.StudentProfile;
import com.campusone.entity.Subject;
import com.campusone.entity.TimetableEntry;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.TimetableRepository;
import com.campusone.repository.UserRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TimetableService {
    private final TimetableRepository timetableRepository;
    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;

    public List<TimetableEntryDto> forDepartment(Long departmentId, Integer semester) {
        if (semester != null) {
            return this.timetableRepository.findByDepartmentIdAndSemester(departmentId, semester).stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());
        }
        return this.timetableRepository.findByDepartmentId(departmentId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public List<TimetableEntryDto> forStudentOrStaff(User viewer, Integer semester) {
        if (viewer.scopeDepartment() == null) {
            return List.of();
        }
        if ((viewer.getRole() == Role.STAFF || viewer.getRole() == Role.HOD) && semester == null) {
            return this.timetableRepository.findByDepartmentId(viewer.scopeDepartment().getId()).stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());
        }
        Integer sem = semester != null ? semester : this.resolveSemester(viewer);
        return this.timetableRepository.findByDepartmentIdAndSemester(viewer.scopeDepartment().getId(), sem).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public List<TimetableEntryDto> forStaffFaculty(User faculty) {
        return this.timetableRepository.findByFacultyId(faculty.getId()).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public List<TimetableEntryDto> todayFor(User viewer) {
        String today = LocalDate.now().getDayOfWeek().name().substring(0, 3).toUpperCase();
        String day = switch (today) {
            case "MON" -> "MON";
            case "TUE" -> "TUE";
            case "WED" -> "WED";
            case "THU" -> "THU";
            case "FRI" -> "FRI";
            case "SAT" -> "SAT";
            default -> "SUN";
        };
        Integer sem = this.resolveSemester(viewer);
        if (viewer.scopeDepartment() == null) {
            return List.of();
        }
        return this.timetableRepository.findByDepartmentIdAndSemesterAndDayOfWeek(viewer.scopeDepartment().getId(), sem, day).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private Integer resolveSemester(User u) {
        if (u.getRole() == Role.STUDENT) {
            return this.studentProfileRepository.findByUserId(u.getId())
                    .map(StudentProfile::getCurrentSemester)
                    .orElse(1);
        }
        return 1;
    }

    public TimetableEntryDto create(User actor, TimetableEntryRequest req) {
        TimetableEntry e = this.buildAndValidate(req, null);
        e = this.timetableRepository.save(e);
        return this.toDto(e);
    }

    public TimetableEntryDto createForStaff(User staff, TimetableEntryRequest req) {
        if (staff.scopeDepartment() == null) {
            throw ApiException.badRequest("Staff account has no department assigned");
        }
        req.setDepartmentId(staff.scopeDepartment().getId());
        TimetableEntry e = this.buildAndValidate(req, null);
        e = this.timetableRepository.save(e);
        return this.toDto(e);
    }

    public List<Map<String, Object>> bulkCreate(User actor, List<TimetableEntryRequest> requests) {
        List<Map<String, Object>> results = new ArrayList<>();
        int i = 0;
        for (TimetableEntryRequest req : requests) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("index", i);
            try {
                TimetableEntryDto dto = this.create(actor, req);
                row.put("success", true);
                row.put("entry", dto);
            } catch (ApiException e) {
                row.put("success", false);
                row.put("error", e.getMessage());
            }
            results.add(row);
            ++i;
        }
        return results;
    }

    public TimetableEntryDto update(User actor, Long id, TimetableEntryRequest req) {
        TimetableEntry e = this.timetableRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Timetable entry not found"));
        this.applyRequest(e, req);
        e = this.timetableRepository.save(e);
        return this.toDto(e);
    }

    public TimetableEntryDto updateForStaff(User staff, Long id, TimetableEntryRequest req) {
        TimetableEntry e = this.timetableRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Timetable entry not found"));
        if (staff.scopeDepartment() == null || !e.getDepartment().getId().equals(staff.scopeDepartment().getId())) {
            throw ApiException.unauthorized("Entry is outside your department");
        }
        return this.update(staff, id, req);
    }

    public void delete(Long id) {
        this.timetableRepository.deleteById(id);
    }

    public void deleteForStaff(User staff, Long id) {
        TimetableEntry e = this.timetableRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Timetable entry not found"));
        if (staff.scopeDepartment() == null || !e.getDepartment().getId().equals(staff.scopeDepartment().getId())) {
            throw ApiException.unauthorized("Entry is outside your department");
        }
        this.timetableRepository.deleteById(id);
    }

    public int deleteAll(Long departmentId, Integer semester, String section) {
        this.timetableRepository.deleteByDepartmentSemesterSection(
                departmentId, semester, section == null || section.isBlank() ? null : section.trim());
        return 0;
    }

    public int deleteAllForStaff(User staff, Integer semester, String section) {
        if (staff.scopeDepartment() == null) {
            throw ApiException.badRequest("Staff account has no department assigned");
        }
        this.deleteAll(staff.scopeDepartment().getId(), semester, section);
        return 0;
    }

    private TimetableEntry buildAndValidate(TimetableEntryRequest req, Long excludeId) {
        TimetableEntry e = new TimetableEntry();
        this.applyRequest(e, req);
        this.validateTimes(e);
        this.checkOverlap(e, excludeId);
        return e;
    }

    private void applyRequest(TimetableEntry e, TimetableEntryRequest req) {
        Department dept = this.departmentRepository.findById(req.getDepartmentId())
                .orElseThrow(() -> ApiException.notFound("Department not found"));
        Subject subject = this.subjectRepository.findById(req.getSubjectId())
                .orElseThrow(() -> ApiException.notFound("Subject not found"));
        User faculty = req.getFacultyId() != null
                ? this.userRepository.findById(req.getFacultyId())
                        .orElseThrow(() -> ApiException.notFound("Faculty not found"))
                : null;
        User substitute = req.getSubstituteFacultyId() != null
                ? this.userRepository.findById(req.getSubstituteFacultyId())
                        .orElseThrow(() -> ApiException.notFound("Substitute faculty not found"))
                : null;
        e.setDepartment(dept);
        e.setSemester(req.getSemester());
        e.setSection(req.getSection());
        e.setDayOfWeek(req.getDayOfWeek());
        e.setStartTime(req.getStartTime());
        e.setEndTime(req.getEndTime());
        e.setSubject(subject);
        e.setFaculty(faculty);
        e.setSubstituteFaculty(substitute);
        e.setPeriod(req.getPeriod());
        e.setClassroom(req.getClassroom());
        this.validateTimes(e);
        this.checkOverlap(e, e.getId());
    }

    private void validateTimes(TimetableEntry e) {
        if (e.getEndTime() == null || e.getStartTime() == null || !e.getEndTime().isAfter(e.getStartTime())) {
            throw ApiException.badRequest("End time must be after start time");
        }
    }

    private void checkOverlap(TimetableEntry e, Long excludeId) {
        long overlaps = this.timetableRepository.countOverlapping(
                e.getDepartment().getId(), e.getSemester(), e.getSection(),
                e.getDayOfWeek(), e.getStartTime(), e.getEndTime(), excludeId);
        if (overlaps > 0L) {
            throw ApiException.conflict("Overlapping timetable entry already exists for " + e.getDayOfWeek() + " " + e.getStartTime() + "-" + e.getEndTime());
        }
    }

    private TimetableEntryDto toDto(TimetableEntry e) {
        return TimetableEntryDto.builder()
                .id(e.getId())
                .dayOfWeek(e.getDayOfWeek())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .subjectCode(e.getSubject() != null ? e.getSubject().getCode() : null)
                .subjectName(e.getSubject() != null ? e.getSubject().getName() : null)
                .subjectId(e.getSubject() != null ? e.getSubject().getId() : null)
                .facultyId(e.getFaculty() != null ? e.getFaculty().getId() : null)
                .facultyName(e.getFaculty() != null ? e.getFaculty().getName() : null)
                .substituteFacultyId(e.getSubstituteFaculty() != null ? e.getSubstituteFaculty().getId() : null)
                .substituteFacultyName(e.getSubstituteFaculty() != null ? e.getSubstituteFaculty().getName() : null)
                .period(e.getPeriod())
                .classroom(e.getClassroom())
                .semester(e.getSemester())
                .section(e.getSection())
                .departmentId(e.getDepartment() != null ? e.getDepartment().getId() : null)
                .build();
    }
}
