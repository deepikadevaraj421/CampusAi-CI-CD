package com.campusone.repository;

import com.campusone.entity.HackathonAchievement;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HackathonRepository extends MongoRepository<HackathonAchievement, Long> {
    List<HackathonAchievement> findByStudentIdOrderByYearDesc(Long studentId);

    void deleteByIdAndStudentId(Long id, Long studentId);

    long countByStudentId(Long studentId);

    void deleteByStudentId(Long studentId);
}
