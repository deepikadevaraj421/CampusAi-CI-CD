package com.campusone.repository;

import java.time.LocalTime;

public interface TimetableRepositoryCustom {
    void deleteByDepartmentSemesterSection(Long deptId, Integer semester, String section);

    long countOverlapping(Long deptId, Integer semester, String section, String day, LocalTime start, LocalTime end, Long excludeId);

    void clearFacultyReferences(Long userId);
}
