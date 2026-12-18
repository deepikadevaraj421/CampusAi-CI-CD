package com.campusone.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class CredentialMailService {
    private static final Logger log = LoggerFactory.getLogger(CredentialMailService.class);
    private final JavaMailSender mailSender;
    private final String smtpHost;

    public CredentialMailService(JavaMailSender mailSender, @Value("${spring.mail.host:}") String smtpHost) {
        this.mailSender = mailSender;
        this.smtpHost = smtpHost;
    }

    public boolean isConfigured() {
        return smtpHost != null && !smtpHost.isBlank();
    }

    public void sendCredentials(String email, String name, String tempPassword) {
        if (!isConfigured()) {
            log.info("SMTP not configured; skipping credential email to {}", email);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Your CampusOne AI account credentials");
            message.setText("Hello " + name + ",\n\nYour CampusOne AI account has been created.\nLogin email: "
                    + email + "\nPassword: " + tempPassword);
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Failed to send credential email to {}: {}", email, e.getMessage());
        }
    }
}
