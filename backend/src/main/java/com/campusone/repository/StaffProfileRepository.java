package com.campusone.repository;

import com.campusone.entity.StaffProfile;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StaffProfileRepository extends MongoRepository<StaffProfile, Long> {
    Optional<StaffProfile> findByUserId(Long userId);
}
