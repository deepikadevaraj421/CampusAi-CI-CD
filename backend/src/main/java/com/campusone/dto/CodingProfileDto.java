package com.campusone.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodingProfileDto {
    private String leetcodeUsername;
    private String leetcodeUrl;
    private String leetcodeRank;
    private Integer leetcodeSolved;
    private boolean leetcodeVerified;
    private String skillrackUsername;
    private String skillrackUrl;
    private String skillrackStats;
}
