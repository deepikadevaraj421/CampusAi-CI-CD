package com.campusone.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {
    private long totalStudents;
    private long totalStaff;
    private long totalDepartments;
    private long activeAccounts;
    private long totalAccounts;
    private long accountsCreatedToday;
    private long successfulCreations;
    private long failedCreations;
    private List<DepartmentStat> departmentStats;
    private List<UserDto> recentAccounts;
    private List<ActivityLogDto> recentActivities;
}
