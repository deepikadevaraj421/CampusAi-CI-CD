package com.campusone.repository;

import com.campusone.entity.InternalMark;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InternalMarkRepository extends MongoRepository<InternalMark, Long>, InternalMarkRepositoryCustom {
    List<InternalMark> findByStudentIdAndSemester(Long studentId, Integer semester);

    List<InternalMark> findByStudentId(Long studentId);

    List<InternalMark> findBySubjectIdAndSemester(Long subjectId, Integer semester);

    Optional<InternalMark> findByStudentIdAndSubjectIdAndSemesterAndAssessment(
            Long studentId, Long subjectId, Integer semester, String assessment);

    void deleteByStudentId(Long studentId);
}
