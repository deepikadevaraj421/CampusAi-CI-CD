package com.campusone.config;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Department;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import com.campusone.repository.DepartmentRepository;
import com.campusone.repository.UserRepository;
import java.security.SecureRandom;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:admin@sece.ac.in}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    private static final String[][] DEPARTMENTS = {
            {"CSE", "Computer Science and Engineering"},
            {"AIML", "Artificial Intelligence and Machine Learning"},
            {"IT", "Information Technology"},
            {"ECE", "Electronics and Communication Engineering"},
            {"EEE", "Electrical and Electronics Engineering"},
            {"MECH", "Mechanical Engineering"},
            {"CIVIL", "Civil Engineering"}
    };

    @Override
    public void run(String... args) {
        for (String[] d : DEPARTMENTS) {
            if (!departmentRepository.existsByCodeIgnoreCase(d[0])) {
                departmentRepository.save(Department.builder()
                        .code(d[0])
                        .name(d[1])
                        .active(true)
                        .build());
            }
        }

        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            String password = (adminPassword != null && !adminPassword.isBlank())
                    ? adminPassword
                    : generatePassword();
            if (adminPassword == null || adminPassword.isBlank()) {
                log.warn("ADMIN_PASSWORD not set. Generated temporary admin password for {}: {}", adminEmail, password);
            }
            userRepository.save(User.builder()
                    .name("System Administrator")
                    .email(adminEmail)
                    .passwordHash(passwordEncoder.encode(password))
                    .role(Role.ADMIN)
                    .accountStatus(AccountStatus.ACTIVE)
                    .mustChangePassword(false)
                    .build());
            log.info("Seeded admin account: {}", adminEmail);
        }
    }

    private String generatePassword() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%&*";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; ++i) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}
