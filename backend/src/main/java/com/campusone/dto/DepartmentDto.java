package com.campusone.dto;

import lombok.Data;

@Data
public class DepartmentDto {
    private Long id;
    private String code;
    private String name;
    private boolean active;
    private Long hodId;
    private String hodName;
    private String hodEmail;
}
