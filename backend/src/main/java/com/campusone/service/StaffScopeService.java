package com.campusone.service;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.StaffClassAssignment;
import com.campusone.entity.StaffSubjectAssignment;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.StaffClassAssignmentRepository;
import com.campusone.repository.StaffSubjectAssignmentRepository;
import com.campusone.repository.StudentProfileRepository;
import com.campusone.repository.SubjectRepository;
import com.campusone.repository.UserRepository;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffScopeService {
    private final StaffSubjectAssignmentRepository subjectAssignmentRepository;
    private final StaffClassAssignmentRepository classAssignmentRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final SubjectRepository subjectRepository;

    public Department staffDepartment(User staff) {
        Department dept = staff.scopeDepartment();
        if (dept == null) {
            throw ApiException.badRequest("Staff account has no department assigned");
        }
        return dept;
    }

    public Set<Long> assignedSubjectIds(User staff, Integer semester) {
        List<StaffSubjectAssignment> list = semester != null
                ? subjectAssignmentRepository.findByStaffIdAndSemester(staff.getId(), semester)
                : subjectAssignmentRepository.findByStaffId(staff.getId());
        return list.stream().map(StaffSubjectAssignment::getSubjectId).collect(Collectors.toSet());
    }

    public boolean canTeachSubject(User staff, Long subjectId, Integer semester) {
        if (assignedSubjectIds(staff, semester).contains(subjectId)) {
            return true;
        }
        Department scope = staff.scopeDepartment();
        if (scope == null) {
            return false;
        }
        return subjectRepository.findById(subjectId)
                .map(s -> s.getDepartment() != null && s.getDepartment().getId().equals(scope.getId()))
                .orElse(false);
    }

    public List<StaffClassAssignment> classAssignments(User staff) {
        return classAssignmentRepository.findByStaffId(staff.getId());
    }

    public List<User> scopedStudents(User staff) {
        Department dept = staffDepartment(staff);
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT
                        && u.getAccountStatus() == AccountStatus.ACTIVE
                        && u.getDepartment() != null
                        && u.getDepartment().getId().equals(dept.getId()))
                .collect(Collectors.toList());
    }

    public List<User> classStudents(User staff, Integer admissionYear, Integer semester) {
        return scopedStudents(staff).stream()
                .filter(u -> admissionYear == null || Objects.equals(u.getAdmissionYear(), admissionYear))
                .filter(u -> semester == null || studentProfileRepository.findByUserId(u.getId())
                        .map(p -> Objects.equals(p.getCurrentSemester(), semester))
                        .orElse(false))
                .collect(Collectors.toList());
    }

    public User requireScopedStudent(User staff, Long studentId) {
        User student = userRepository.findByIdWithDepartment(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
        if (student.getRole() != Role.STUDENT) {
            throw ApiException.badRequest("Not a student account");
        }
        Department dept = staffDepartment(staff);
        if (student.getDepartment() == null || !student.getDepartment().getId().equals(dept.getId())) {
            throw ApiException.unauthorized("Student is outside your department scope");
        }
        return student;
    }
}
