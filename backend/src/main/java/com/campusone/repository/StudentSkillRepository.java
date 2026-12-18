package com.campusone.repository;

import com.campusone.entity.StudentSkill;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentSkillRepository extends MongoRepository<StudentSkill, Long> {
    List<StudentSkill> findByStudentId(Long studentId);

    void deleteByStudentId(Long studentId);

    default List<String> findAllDistinctSkills() {
        return findAll().stream().map(StudentSkill::getSkill).distinct().toList();
    }
}
