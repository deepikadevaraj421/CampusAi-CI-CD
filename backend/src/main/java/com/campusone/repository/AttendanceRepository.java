package com.campusone.repository;

import com.campusone.entity.Attendance;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AttendanceRepository extends MongoRepository<Attendance, Long>, AttendanceRepositoryCustom {
    List<Attendance> findByStudentIdOrderBySessionDateDesc(Long studentId);

    List<Attendance> findByStudentIdAndSubjectId(Long studentId, Long subjectId);

    List<Attendance> findByStudentIdAndSessionDateBetween(Long studentId, LocalDate from, LocalDate to);

    boolean existsByStudentIdAndSubjectIdAndSessionDateAndPeriod(Long studentId, Long subjectId, LocalDate sessionDate, String period);

    List<Attendance> findByStudentIdAndSubjectIdAndSessionDate(Long studentId, Long subjectId, LocalDate sessionDate);

    default List<Attendance> findSession(Long sid, Long subj, LocalDate date) {
        return findByStudentIdAndSubjectIdAndSessionDate(sid, subj, date);
    }

    List<Attendance> findByStudentIdAndSessionDate(Long studentId, LocalDate sessionDate);

    List<Attendance> findByStudentIdIn(Collection<Long> studentIds);

    void deleteByStudentId(Long studentId);
}
