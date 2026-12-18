package com.campusone.service;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.StaffDepartmentAccess;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.StaffDepartmentAccessRepository;
import com.campusone.repository.UserRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DepartmentAccessService {
    private final StaffDepartmentAccessRepository accessRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public List<Department> accessibleDepartments(User staff) {
        if (staff.getRole() == Role.ADMIN) {
            return departmentRepository.findAll();
        }
        Set<Long> ids = new LinkedHashSet<>();
        if (staff.getDepartment() != null) {
            ids.add(staff.getDepartment().getId());
        }
        if (staff.getRole() == Role.STAFF) {
            accessRepository.findByStaffIdAndStatus(staff.getId(), StaffDepartmentAccess.Status.ACTIVE)
                    .stream()
                    .map(StaffDepartmentAccess::getDepartmentId)
                    .forEach(ids::add);
        }
        Map<Long, Department> byId = StreamSupport.stream(departmentRepository.findAllById(ids).spliterator(), false)
                .collect(Collectors.toMap(Department::getId, d -> d));
        return ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    public Department resolveStaffScope(User staff, Long departmentId) {
        if (staff.getRole() == Role.ADMIN) {
            if (departmentId == null) {
                return staff.getDepartment();
            }
            return departmentRepository.findById(departmentId)
                    .orElseThrow(() -> ApiException.notFound("Department not found"));
        }
        if (staff.getRole() != Role.STAFF && staff.getRole() != Role.HOD) {
            throw ApiException.unauthorized("Insufficient privileges");
        }
        Department scope = departmentId == null
                ? staff.getDepartment()
                : departmentRepository.findById(departmentId)
                        .orElseThrow(() -> ApiException.notFound("Department not found"));
        if (scope == null) {
            throw ApiException.badRequest("No department assigned to this account");
        }
        boolean allowed = staff.getDepartment() != null && staff.getDepartment().getId().equals(scope.getId());
        if (!allowed && staff.getRole() == Role.STAFF) {
            allowed = accessRepository.findByStaffIdAndDepartmentId(staff.getId(), scope.getId())
                    .map(a -> a.getStatus() == StaffDepartmentAccess.Status.ACTIVE)
                    .orElse(false);
        }
        if (!allowed) {
            throw ApiException.forbidden("No access to department " + scope.getCode());
        }
        return scope;
    }

    public Department applyStaffScope(User staff, Long departmentId) {
        Department scope = resolveStaffScope(staff, departmentId);
        staff.setEffectiveDepartment(scope);
        return scope;
    }

    public Department hodDepartment(User hod) {
        if (hod.getRole() != Role.HOD || hod.getDepartment() == null) {
            throw ApiException.forbidden("Not a department HOD");
        }
        return hod.getDepartment();
    }

    public StaffDepartmentAccess grant(User hod, Long staffId, Long departmentId) {
        Department dept = hodDepartment(hod);
        if (departmentId != null && !departmentId.equals(dept.getId())) {
            throw ApiException.forbidden("HOD can only manage their own department");
        }
        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> ApiException.notFound("Staff not found"));
        if (staff.getRole() != Role.STAFF) {
            throw ApiException.badRequest("Only STAFF accounts can receive department access");
        }
        if (staff.getDepartment() != null && staff.getDepartment().getId().equals(dept.getId())) {
            throw ApiException.badRequest("Staff already belongs to this department (home department)");
        }
        StaffDepartmentAccess access = accessRepository.findByStaffIdAndDepartmentId(staff.getId(), dept.getId())
                .orElseGet(() -> StaffDepartmentAccess.builder()
                        .staff(staff)
                        .staffId(staff.getId())
                        .department(dept)
                        .departmentId(dept.getId())
                        .build());
        access.setStatus(StaffDepartmentAccess.Status.ACTIVE);
        access.setGrantedBy(hod);
        access.setGrantedAt(Instant.now());
        access.setRevokedAt(null);
        StaffDepartmentAccess saved = accessRepository.save(access);
        activityLogService.log(hod.getEmail(), "DEPT_ACCESS_GRANTED", "Granted " + dept.getCode() + " access to " + staff.getEmail());
        return saved;
    }

    public void revoke(User hod, Long staffId, Long departmentId) {
        Department dept = hodDepartment(hod);
        if (departmentId != null && !departmentId.equals(dept.getId())) {
            throw ApiException.forbidden("HOD can only manage their own department");
        }
        StaffDepartmentAccess access = accessRepository.findByStaffIdAndDepartmentId(staffId, dept.getId())
                .orElseThrow(() -> ApiException.notFound("No access record for this department"));
        access.setStatus(StaffDepartmentAccess.Status.REVOKED);
        access.setRevokedAt(Instant.now());
        accessRepository.save(access);
        activityLogService.log(hod.getEmail(), "DEPT_ACCESS_REVOKED", "Revoked " + dept.getCode() + " access from staff id " + staffId);
    }

    public List<Map<String, Object>> staffAccessList(User hod) {
        Department dept = hodDepartment(hod);
        List<User> staff = userRepository.findByRoleAndDepartmentIdOrderByName(Role.STAFF, dept.getId());
        Map<Long, StaffDepartmentAccess> accessByStaff = accessRepository.findByDepartmentId(dept.getId()).stream()
                .collect(Collectors.toMap(StaffDepartmentAccess::getStaffId, a -> a, (a, b) -> a));
        return staff.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("email", s.getEmail());
            m.put("homeDepartment", dept.getCode());
            StaffDepartmentAccess a = accessByStaff.get(s.getId());
            m.put("accessStatus", "HOME");
            m.put("grantedAt", a != null ? a.getGrantedAt() : null);
            m.put("grantedBy", a != null && a.getGrantedBy() != null ? a.getGrantedBy().getName() : null);
            return m;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> grantedStaffList(User hod) {
        Department dept = hodDepartment(hod);
        return accessRepository.findByDepartmentId(dept.getId()).stream()
                .filter(a -> a.getStaff() != null)
                .map(a -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", a.getStaff().getId());
                    m.put("name", a.getStaff().getName());
                    m.put("email", a.getStaff().getEmail());
                    m.put("homeDepartment", a.getStaff().getDepartment() != null ? a.getStaff().getDepartment().getCode() : null);
                    m.put("accessStatus", a.getStatus().name());
                    m.put("grantedAt", a.getGrantedAt());
                    m.put("revokedAt", a.getRevokedAt());
                    m.put("grantedBy", a.getGrantedBy() != null ? a.getGrantedBy().getName() : null);
                    return m;
                }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> grantableStaff(User hod, String search) {
        Department dept = hodDepartment(hod);
        String q = search == null ? "" : search.toLowerCase(Locale.ROOT);
        Map<Long, StaffDepartmentAccess> existing = accessRepository.findByDepartmentId(dept.getId()).stream()
                .collect(Collectors.toMap(StaffDepartmentAccess::getStaffId, a -> a, (a, b) -> a));
        return userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STAFF
                        && u.getAccountStatus() == AccountStatus.ACTIVE
                        && (u.getDepartment() == null || !u.getDepartment().getId().equals(dept.getId())))
                .filter(u -> q.isEmpty()
                        || u.getName().toLowerCase(Locale.ROOT).contains(q)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(q))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", u.getId());
                    m.put("name", u.getName());
                    m.put("email", u.getEmail());
                    m.put("homeDepartment", u.getDepartment() != null ? u.getDepartment().getCode() : null);
                    StaffDepartmentAccess a = existing.get(u.getId());
                    m.put("accessStatus", a == null ? "NONE" : a.getStatus().name());
                    return m;
                }).collect(Collectors.toList());
    }
}
