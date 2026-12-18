package com.campusone.controller;

import com.campusone.dto.AccountResult;
import com.campusone.dto.BulkCreateRequest;
import com.campusone.dto.CreateAccountRequest;
import com.campusone.service.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;

    @PostMapping("/create")
    public ResponseEntity<AccountResult> create(
            @Valid @RequestBody CreateAccountRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.accountService.createAccount(request, admin.getUsername(), "MANUAL"));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<AccountResult>> bulk(
            @RequestBody BulkCreateRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        String source = request.getSource() != null ? request.getSource() : "MANUAL";
        return ResponseEntity.ok(this.accountService.createBulk(request.getAccounts(), admin.getUsername(), source));
    }
}
