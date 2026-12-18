package com.campusone.repository;

import com.campusone.entity.Announcement;
import com.campusone.entity.User;
import java.util.List;

public interface AnnouncementRepositoryCustom {
    List<Announcement> findVisible(Long deptId, Integer semester);

    void reassignPublishedBy(Long userId, User admin);
}
