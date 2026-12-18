package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "refresh_tokens")
public class RefreshToken {
    @Id
    private Long id;

    @Indexed
    private Long userId;

    @DocumentReference(lazy = false)
    private User user;

    @Indexed(unique = true)
    private String token;

    private Instant expiryDate;

    @Builder.Default
    private boolean revoked = false;

    public void setUser(User user) {
        this.user = user;
        this.userId = user != null ? user.getId() : null;
    }
}
