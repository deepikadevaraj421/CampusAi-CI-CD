package com.campusone.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HackathonDto {
    private Long id;
    private String name;
    private Integer year;
    private String projectTitle;
    private String achievementType;
    private boolean hasCertificate;
}
