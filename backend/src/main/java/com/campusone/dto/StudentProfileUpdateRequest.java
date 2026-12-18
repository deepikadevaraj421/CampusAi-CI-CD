package com.campusone.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Data;

@Data
public class StudentProfileUpdateRequest {
    @Size(max = 150)
    private String name;

    @Size(max = 20)
    private String phone;

    @Size(max = 30)
    private String registerNumber;

    private LocalDate dateOfBirth;

    @Size(max = 500)
    private String address;

    private Integer currentSemester;

    @Size(max = 100)
    private String primaryDomain;

    @Size(max = 100)
    private String secondaryDomain;

    @Size(max = 100)
    private String thirdDomain;

    private List<String> skills;

    @Size(max = 100)
    private String leetcodeUsername;

    @Size(max = 300)
    private String leetcodeUrl;

    @Size(max = 100)
    private String leetcodeRank;

    private Integer leetcodeSolved;

    @Size(max = 100)
    private String skillrackUsername;

    @Size(max = 300)
    private String skillrackUrl;

    @Size(max = 300)
    private String skillrackStats;
}
