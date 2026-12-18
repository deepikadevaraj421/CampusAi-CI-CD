package com.campusone.repository;

import com.campusone.entity.StaffClassAssignment;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StaffClassAssignmentRepository extends MongoRepository<StaffClassAssignment, Long> {
    List<StaffClassAssignment> findByStaffId(Long staffId);

    boolean existsByStaffIdAndDepartmentIdAndSemesterAndSection(
            Long staffId, Long departmentId, Integer semester, String section);

    void deleteByStaffId(Long staffId);
}
