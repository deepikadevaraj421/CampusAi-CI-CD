package com.campusone.dto;

import lombok.Data;

@Data
public class CredentialViewResponse {
    private Long userId;
    private String name;
    private String email;
    private String role;
    private String department;
    private String status;
    private String initialPassword;
}
