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
public class StaffOverviewDto {
    private Long id;
    private String name;
    private String email;
    private String departmentName;
    private String departmentCode;
    private String designation;
    private List<SubjectDto> assignedSubjects;
    private List<String> assignedClasses;
    private long totalStudentsInScope;
    private List<AnnouncementDto> recentAnnouncements;
    private List<CampusEventDto> upcomingEvents;
}
