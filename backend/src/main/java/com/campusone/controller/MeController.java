package com.campusone.controller;

import com.campusone.dto.AuthResponse;
import com.campusone.entity.User;
import com.campusone.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class MeController {
    private final CurrentUserService currentUserService;

    @GetMapping("/me")
    public ResponseEntity<AuthResponse.UserInfo> me() {
        User u = this.currentUserService.current();
        AuthResponse.UserInfo info = AuthResponse.UserInfo.builder()
                .id(u.getId())
                .name(u.getName())
                .email(u.getEmail())
                .role(u.getRole().name())
                .admissionYear(u.getAdmissionYear())
                .mustChangePassword(u.isMustChangePassword())
                .build();
        if (u.getDepartment() != null) {
            info.setDepartmentCode(u.getDepartment().getCode());
            info.setDepartmentName(u.getDepartment().getName());
            info.setDepartmentId(u.getDepartment().getId());
        }
        return ResponseEntity.ok(info);
    }
}
