package com.campusone.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AiCommandRequest {
    @NotBlank
    private String command;
}
