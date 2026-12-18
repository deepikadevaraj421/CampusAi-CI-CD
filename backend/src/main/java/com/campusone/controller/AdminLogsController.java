package com.campusone.controller;

import com.campusone.dto.ActivityLogDto;
import com.campusone.entity.AdminActivityLog;
import com.campusone.repository.AdminActivityLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminLogsController {
    private final AdminActivityLogRepository repository;

    @GetMapping("/logs")
    public ResponseEntity<Page<ActivityLogDto>> logs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(this.repository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(this::toDto));
    }

    private ActivityLogDto toDto(AdminActivityLog l) {
        return ActivityLogDto.builder()
                .id(l.getId())
                .adminEmail(l.getAdminEmail())
                .action(l.getAction())
                .details(l.getDetails())
                .createdAt(l.getCreatedAt() != null ? l.getCreatedAt().toString() : null)
                .build();
    }
}
