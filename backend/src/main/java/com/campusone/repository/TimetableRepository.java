package com.campusone.repository;

import com.campusone.entity.TimetableEntry;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TimetableRepository extends MongoRepository<TimetableEntry, Long>, TimetableRepositoryCustom {
    List<TimetableEntry> findByDepartmentIdAndSemester(Long departmentId, Integer semester);

    List<TimetableEntry> findByDepartmentId(Long departmentId);

    List<TimetableEntry> findByFacultyId(Long facultyId);

    List<TimetableEntry> findByDepartmentIdAndSemesterAndDayOfWeek(Long departmentId, Integer semester, String dayOfWeek);

    List<TimetableEntry> findByDepartmentIdAndSemesterAndSection(Long departmentId, Integer semester, String section);
}
