package com.campusone.repository;

import com.campusone.entity.Arrear;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ArrearRepository extends MongoRepository<Arrear, Long>, ArrearRepositoryCustom {
    List<Arrear> findByStudentIdAndStatus(Long studentId, Arrear.Status status);

    List<Arrear> findByStudentId(Long studentId);

    long countByStudentIdAndStatus(Long studentId, Arrear.Status status);

    void deleteByStudentId(Long studentId);
}
