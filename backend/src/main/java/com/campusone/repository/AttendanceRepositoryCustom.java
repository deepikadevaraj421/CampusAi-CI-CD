package com.campusone.repository;

import java.util.List;

public interface AttendanceRepositoryCustom {
    List<Object[]> countByStatusForStudent(Long studentId);

    void clearMarkedBy(Long userId);
}
