package com.campusone.repository;

import com.campusone.entity.CampusEvent;
import com.campusone.entity.User;
import java.time.LocalDateTime;
import java.util.List;

public interface CampusEventRepositoryCustom {
    List<CampusEvent> findUpcoming(Long deptId, LocalDateTime from);

    void reassignCreatedBy(Long userId, User admin);
}
