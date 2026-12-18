package com.campusone.repository;

import com.campusone.entity.InternalMark;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class InternalMarkRepositoryImpl implements InternalMarkRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public void clearUpdatedBy(Long userId) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("updatedById").is(userId)),
                new Update().unset("updatedById").unset("updatedBy"),
                InternalMark.class
        );
    }
}
