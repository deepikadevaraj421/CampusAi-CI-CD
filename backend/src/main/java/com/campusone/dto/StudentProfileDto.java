package com.campusone.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentProfileDto {
    private Long userId;
    private String name;
    private String email;
    private String departmentName;
    private String departmentCode;
    private Integer admissionYear;
    private Integer currentSemester;
    private String phone;
    private String registerNumber;
    private LocalDate dateOfBirth;
    private String address;
    private String primaryDomain;
    private String secondaryDomain;
    private String thirdDomain;
    private List<String> skills;
    private CodingProfileDto coding;
    private String resumeFileName;
    private Instant resumeUploadedAt;
    private boolean resumeAvailable;
    private List<HackathonDto> hackathons;
}
