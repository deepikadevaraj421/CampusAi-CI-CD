package com.campusone.repository;

import com.campusone.entity.AccountCreationHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountCreationHistoryRepository extends MongoRepository<AccountCreationHistory, Long> {
    Page<AccountCreationHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(String status);
}
