package com.campusone.repository;

import com.campusone.entity.StaffSubjectAssignment;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StaffSubjectAssignmentRepository extends MongoRepository<StaffSubjectAssignment, Long> {
    List<StaffSubjectAssignment> findByStaffId(Long staffId);

    List<StaffSubjectAssignment> findByStaffIdAndSemester(Long staffId, Integer semester);

    boolean existsByStaffIdAndSubjectIdAndSemester(Long staffId, Long subjectId, Integer semester);

    void deleteByStaffIdAndSubjectIdAndSemester(Long staffId, Long subjectId, Integer semester);

    void deleteByStaffId(Long staffId);
}
