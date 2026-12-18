package com.campusone.repository;

import com.campusone.entity.Announcement;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AnnouncementRepository extends MongoRepository<Announcement, Long>, AnnouncementRepositoryCustom {
    List<Announcement> findAllByOrderByPublishedAtDesc();
}
