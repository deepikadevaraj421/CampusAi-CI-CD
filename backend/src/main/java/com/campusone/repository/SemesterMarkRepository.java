package com.campusone.repository;

import com.campusone.entity.SemesterMark;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SemesterMarkRepository extends MongoRepository<SemesterMark, Long>, SemesterMarkRepositoryCustom {
    List<SemesterMark> findByStudentIdAndSemester(Long studentId, Integer semester);

    List<SemesterMark> findByStudentId(Long studentId);

    List<SemesterMark> findBySubjectIdAndSemester(Long subjectId, Integer semester);

    Optional<SemesterMark> findByStudentIdAndSubjectIdAndSemester(Long studentId, Long subjectId, Integer semester);

    void deleteByStudentId(Long studentId);
}
