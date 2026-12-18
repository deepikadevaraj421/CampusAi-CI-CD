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
@Document(collection = "admin_activity_logs")
public class AdminActivityLog {
    @Id
    private Long id;

    private String adminEmail;
    private String action;
    private String details;

    @Indexed
    @Builder.Default
    private Instant createdAt = Instant.now();
}
