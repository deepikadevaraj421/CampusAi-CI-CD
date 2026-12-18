package com.campusone.repository;

import com.campusone.entity.StudyMaterial;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudyMaterialRepository extends MongoRepository<StudyMaterial, Long>, StudyMaterialRepositoryCustom {
    List<StudyMaterial> findByUploadedByIdOrderByCreatedAtDesc(Long uploadedById);

    Optional<StudyMaterial> findByIdAndUploadedById(Long id, Long uploadedById);
}
