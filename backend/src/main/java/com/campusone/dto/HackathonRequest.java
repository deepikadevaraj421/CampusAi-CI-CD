package com.campusone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class HackathonRequest {
    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Min(2000)
    @Max(2100)
    private Integer year;

    @Size(max = 300)
    private String projectTitle;

    @Pattern(regexp = "WINNER|RUNNER_UP|PARTICIPANT|OTHER")
    private String achievementType = "PARTICIPANT";
}
