package com.campusone.repository;

import com.campusone.entity.Subject;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubjectRepository extends MongoRepository<Subject, Long> {
    List<Subject> findByDepartmentIdAndSemester(Long departmentId, Integer semester);

    List<Subject> findByDepartmentId(Long departmentId);

    Optional<Subject> findByCodeIgnoreCase(String code);
}
