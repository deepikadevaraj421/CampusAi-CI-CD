package com.campusone.entity;

import java.time.Instant;
import java.time.LocalDate;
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
@Document(collection = "student_profiles")
public class StudentProfile {
    @Id
    private Long userId;

    @DocumentReference(lazy = false)
    private User user;

    private String phone;
    private String registerNumber;
    private LocalDate dateOfBirth;
    private String address;
    private String profileImagePath;
    private Integer currentSemester;
    private String primaryDomain;
    private String secondaryDomain;
    private String thirdDomain;
    private String leetcodeUsername;
    private String leetcodeUrl;
    private String leetcodeRank;
    private Integer leetcodeSolved;

    @Builder.Default
    private boolean leetcodeVerified = false;

    private String skillrackUsername;
    private String skillrackUrl;
    private String skillrackStats;
    private String resumePath;
    private String resumeFileName;
    private Instant resumeUploadedAt;

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public void setUser(User user) {
        this.user = user;
        this.userId = user != null ? user.getId() : this.userId;
    }
}
