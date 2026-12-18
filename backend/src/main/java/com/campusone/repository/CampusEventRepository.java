package com.campusone.repository;

import com.campusone.entity.CampusEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CampusEventRepository extends MongoRepository<CampusEvent, Long>, CampusEventRepositoryCustom {
}
