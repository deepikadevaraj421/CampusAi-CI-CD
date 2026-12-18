package com.campusone.repository;

import com.campusone.entity.AdminActivityLog;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminActivityLogRepository extends MongoRepository<AdminActivityLog, Long> {
    Page<AdminActivityLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<AdminActivityLog> findTop10ByOrderByCreatedAtDesc();
}
