package com.campusone.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccountResult {
    private boolean success;
    private String name;
    private String email;
    private String message;
    private String temporaryPassword;

    public static AccountResult ok(String name, String email) {
        return AccountResult.builder()
                .success(true)
                .name(name)
                .email(email)
                .message("Account created successfully")
                .build();
    }

    public static AccountResult fail(String name, String email, String message) {
        return AccountResult.builder()
                .success(false)
                .name(name)
                .email(email)
                .message(message)
                .build();
    }
}
