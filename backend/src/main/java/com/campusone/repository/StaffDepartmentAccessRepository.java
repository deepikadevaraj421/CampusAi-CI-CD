package com.campusone.repository;

import com.campusone.entity.StaffDepartmentAccess;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StaffDepartmentAccessRepository extends MongoRepository<StaffDepartmentAccess, Long>, StaffDepartmentAccessRepositoryCustom {
    List<StaffDepartmentAccess> findByStaffId(Long staffId);

    List<StaffDepartmentAccess> findByDepartmentId(Long departmentId);

    Optional<StaffDepartmentAccess> findByStaffIdAndDepartmentId(Long staffId, Long departmentId);

    List<StaffDepartmentAccess> findByStaffIdAndStatus(Long staffId, StaffDepartmentAccess.Status status);

    List<StaffDepartmentAccess> findByDepartmentIdAndStatus(Long departmentId, StaffDepartmentAccess.Status status);

    void deleteByStaffId(Long staffId);
}
