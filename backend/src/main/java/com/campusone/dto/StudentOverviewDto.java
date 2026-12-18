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
public class StudentOverviewDto {
    private Long id;
    private String name;
    private String email;
    private String departmentName;
    private String departmentCode;
    private Integer admissionYear;
    private Integer currentSemester;
    private Double attendancePercentage;
    private Double internalAverage;
    private long arrearCount;
    private List<AnnouncementDto> recentAnnouncements;
    private List<CampusEventDto> upcomingEvents;
    private List<StudyMaterialDto> recentMaterials;
}
