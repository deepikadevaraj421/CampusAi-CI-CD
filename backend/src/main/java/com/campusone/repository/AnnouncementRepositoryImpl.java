package com.campusone.repository;

import com.campusone.entity.Announcement;
import com.campusone.entity.User;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class AnnouncementRepositoryImpl implements AnnouncementRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public List<Announcement> findVisible(Long deptId, Integer semester) {
        List<Criteria> criteria = new ArrayList<>();
        if (deptId != null) {
            criteria.add(new Criteria().orOperator(
                    Criteria.where("departmentId").isNull(),
                    Criteria.where("departmentId").is(deptId)
            ));
        } else {
            criteria.add(Criteria.where("departmentId").isNull());
        }
        if (semester != null) {
            criteria.add(new Criteria().orOperator(
                    Criteria.where("targetSemester").isNull(),
                    Criteria.where("targetSemester").is(semester)
            ));
        }
        Query query = new Query(new Criteria().andOperator(criteria.toArray(Criteria[]::new)))
                .with(Sort.by(Sort.Direction.DESC, "publishedAt"));
        return mongoTemplate.find(query, Announcement.class);
    }

    @Override
    public void reassignPublishedBy(Long userId, User admin) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("publishedById").is(userId)),
                new Update().set("publishedById", admin.getId()).set("publishedBy", admin.getId()),
                Announcement.class
        );
    }
}
