package com.campusone.service;

import com.campusone.dto.AccountResult;
import com.campusone.dto.CreateAccountRequest;
import com.campusone.entity.AccountCreationHistory;
import com.campusone.entity.AccountStatus;
import com.campusone.entity.CredentialStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.AccountCreationHistoryRepository;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.UserRepository;
import com.campusone.util.PasswordGenerator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final AccountCreationHistoryRepository historyRepository;
    private final EmailGenerationService emailGenerationService;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;
    private final CredentialMailService credentialMailService;
    private final CredentialCryptoService credentialCryptoService;

    public AccountResult createAccount(CreateAccountRequest request, String adminEmail, String source) {
        Role role;
        try {
            role = Role.valueOf(request.getRole().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return AccountResult.fail(request.getName(), null, "Invalid role: " + request.getRole());
        }
        if (role == Role.ADMIN) {
            return AccountResult.fail(request.getName(), null, "Admin accounts cannot be created here");
        }
        Department dept = departmentRepository.findByCodeIgnoreCase(request.getDepartmentCode().trim()).orElse(null);
        if (dept == null) {
            return fail(request, adminEmail, source, null, "Unknown department code: " + request.getDepartmentCode());
        }
        if (!dept.isActive()) {
            return fail(request, adminEmail, source, null, "Department '" + dept.getName() + "' is inactive");
        }
        if (role == Role.STUDENT && request.getAdmissionYear() == null) {
            return fail(request, adminEmail, source, null, "Admission year is required for students");
        }
        String email;
        try {
            email = emailGenerationService.generate(request.getName(), role, dept, request.getInitial(), request.getAdmissionYear());
        } catch (ApiException e) {
            return fail(request, adminEmail, source, null, e.getMessage());
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return fail(request, adminEmail, source, email, "Duplicate account: " + email + " already exists. Please review.");
        }

        boolean mustChange = false;
        String tempPassword = (role == Role.STUDENT && request.getAdmissionYear() != null)
                ? PasswordGenerator.institutionalPassword(dept.getCode(), request.getAdmissionYear())
                : ((role == Role.STAFF || role == Role.HOD) && dept.getCode() != null
                ? "sece" + dept.getCode().toLowerCase(Locale.ROOT)
                : PasswordGenerator.generateTemporaryPassword());

        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(tempPassword))
                .role(role)
                .department(dept)
                .departmentId(dept.getId())
                .admissionYear(role == Role.STUDENT ? request.getAdmissionYear() : null)
                .initial(request.getInitial())
                .accountStatus(AccountStatus.ACTIVE)
                .mustChangePassword(mustChange)
                .initialPasswordEnc(credentialCryptoService.encrypt(tempPassword))
                .credentialStatus(CredentialStatus.AVAILABLE)
                .build();
        user = userRepository.save(user);

        historyRepository.save(AccountCreationHistory.builder()
                .userId(user.getId())
                .adminEmail(adminEmail)
                .role(role.name())
                .name(user.getName())
                .email(email)
                .source(source == null ? "MANUAL" : source)
                .status("SUCCESS")
                .message("Account created")
                .createdAt(Instant.now())
                .build());
        activityLogService.log(adminEmail, "ACCOUNT_CREATED", role + " account created: " + email);

        if (Boolean.TRUE.equals(request.getSendEmail())) {
            credentialMailService.sendCredentials(email, user.getName(), tempPassword);
        }
        AccountResult result = AccountResult.ok(user.getName(), email);
        result.setTemporaryPassword(tempPassword);
        return result;
    }

    public List<AccountResult> createBulk(List<CreateAccountRequest> requests, String adminEmail, String source) {
        List<AccountResult> results = new ArrayList<>();
        if (requests == null) {
            return results;
        }
        for (CreateAccountRequest req : requests) {
            results.add(createAccount(req, adminEmail, source));
        }
        return results;
    }

    private AccountResult fail(CreateAccountRequest req, String adminEmail, String source, String email, String message) {
        historyRepository.save(AccountCreationHistory.builder()
                .adminEmail(adminEmail)
                .role(req.getRole() == null ? "UNKNOWN" : req.getRole().toUpperCase(Locale.ROOT))
                .name(req.getName() == null ? "" : req.getName())
                .email(email == null ? "" : email)
                .source(source == null ? "MANUAL" : source)
                .status("FAILED")
                .message(message)
                .createdAt(Instant.now())
                .build());
        return AccountResult.fail(req.getName(), email, message);
    }
}
