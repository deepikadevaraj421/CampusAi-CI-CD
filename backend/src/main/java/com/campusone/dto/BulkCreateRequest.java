package com.campusone.dto;

import java.util.List;
import lombok.Data;

@Data
public class BulkCreateRequest {
    private List<CreateAccountRequest> accounts;
    private String source;
}
