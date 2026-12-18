package com.campusone.repository;

import com.campusone.entity.Role;
import com.campusone.entity.StudentProfile;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentProfileRepository extends MongoRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUserId(Long userId);

    default List<StudentProfile> findAllWithUser() {
        return findAll().stream()
                .filter(sp -> sp.getUser() != null && sp.getUser().getRole() == Role.STUDENT)
                .toList();
    }
}
