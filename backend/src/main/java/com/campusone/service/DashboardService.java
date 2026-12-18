package com.campusone.service;

import com.campusone.dto.ActivityLogDto;
import com.campusone.dto.DashboardStats;
import com.campusone.dto.DepartmentStat;
import com.campusone.dto.UserDto;
import com.campusone.entity.AccountStatus;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import com.campusone.repository.AccountCreationHistoryRepository;
import com.campusone.repository.AdminActivityLogRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final AccountCreationHistoryRepository historyRepository;
    private final AdminActivityLogRepository activityLogRepository;

    public DashboardStats getStats() {
        long students = userRepository.countByRole(Role.STUDENT);
        long staff = userRepository.countByRole(Role.STAFF);
        long depts = departmentRepository.count();
        long active = userRepository.countByAccountStatus(AccountStatus.ACTIVE);
        long total = userRepository.count();
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        long createdToday = userRepository.countCreatedSince(startOfDay);

        List<DepartmentStat> deptStats = departmentRepository.findAll().stream()
                .map(d -> DepartmentStat.builder()
                        .departmentId(d.getId())
                        .code(d.getCode())
                        .name(d.getName())
                        .userCount(userRepository.countByDepartmentId(d.getId()))
                        .build())
                .toList();

        List<UserDto> recent = userRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(this::toUserDto)
                .toList();

        List<ActivityLogDto> activities = activityLogRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(l -> ActivityLogDto.builder()
                        .id(l.getId())
                        .adminEmail(l.getAdminEmail())
                        .action(l.getAction())
                        .details(l.getDetails())
                        .createdAt(l.getCreatedAt() != null ? l.getCreatedAt().toString() : null)
                        .build())
                .toList();

        return DashboardStats.builder()
                .totalStudents(students)
                .totalStaff(staff)
                .totalDepartments(depts)
                .activeAccounts(active)
                .totalAccounts(total)
                .accountsCreatedToday(createdToday)
                .successfulCreations(historyRepository.countByStatus("SUCCESS"))
                .failedCreations(historyRepository.countByStatus("FAILED"))
                .departmentStats(deptStats)
                .recentAccounts(recent)
                .recentActivities(activities)
                .build();
    }

    private UserDto toUserDto(User u) {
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
        dto.setAccountStatus(u.getAccountStatus().name());
        dto.setCreatedAt(u.getCreatedAt());
        return dto;
    }
}
