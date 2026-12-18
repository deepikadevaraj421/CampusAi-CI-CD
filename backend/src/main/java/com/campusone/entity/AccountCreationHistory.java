package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "account_creation_history")
public class AccountCreationHistory {
    @Id
    private Long id;

    private Long userId;
    private String adminEmail;
    private String role;
    private String name;
    private String email;
    private String source;

    @Indexed
    private String status;

    private String message;

    @Indexed
    @Builder.Default
    private Instant createdAt = Instant.now();
}
