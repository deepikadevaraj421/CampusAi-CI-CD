package com.campusone.entity;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "staff_profiles")
public class StaffProfile {
    @Id
    private Long userId;

    @DocumentReference(lazy = false)
    private User user;

    private String phone;
    private String designation;
    private String staffId;
    private String qualification;
    private Integer experienceYears;
    private String profileImagePath;

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public void setUser(User user) {
        this.user = user;
        this.userId = user != null ? user.getId() : this.userId;
    }
}
