package com.campusone.controller;

import com.campusone.dto.AccountResult;
import com.campusone.dto.AiCommandRequest;
import com.campusone.dto.CreateAccountRequest;
import com.campusone.dto.ParsedAccount;
import com.campusone.service.AccountService;
import com.campusone.service.AiService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/admin/ai")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AiController {
    private final AiService aiService;
    private final AccountService accountService;

    @PostMapping("/parse-command")
    public ResponseEntity<ParsedAccount> parseCommand(@Valid @RequestBody AiCommandRequest request) {
        return ResponseEntity.ok(this.aiService.parseCommand(request.getCommand()));
    }

    @PostMapping("/execute-account-creation")
    public ResponseEntity<AccountResult> execute(
            @RequestBody CreateAccountRequest request,
            @AuthenticationPrincipal UserDetails admin) {
        return ResponseEntity.ok(this.accountService.createAccount(request, admin.getUsername(), "AI"));
    }
}
