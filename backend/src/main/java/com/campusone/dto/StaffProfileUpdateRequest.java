package com.campusone.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StaffProfileUpdateRequest {
    @Size(max = 20)
    private String phone;

    @Size(max = 150)
    private String designation;

    @Size(max = 30)
    private String staffId;

    @Size(max = 200)
    private String qualification;

    private Integer experienceYears;
}
