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
@Document(collection = "hackathon_achievements")
public class HackathonAchievement {
    @Id
    private Long id;

    @Indexed
    private Long studentId;

    @DocumentReference(lazy = false)
    private User student;

    private String name;
    private Integer year;
    private String projectTitle;

    @Builder.Default
    private AchievementType achievementType = AchievementType.PARTICIPANT;

    private String certificatePath;

    @Builder.Default
    private Instant createdAt = Instant.now();

    public void setStudent(User student) {
        this.student = student;
        this.studentId = student != null ? student.getId() : null;
    }

    public enum AchievementType {
        WINNER,
        RUNNER_UP,
        PARTICIPANT,
        OTHER
    }
}
