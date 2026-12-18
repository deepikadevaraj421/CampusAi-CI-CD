package com.campusone.repository;

import com.campusone.entity.StaffDepartmentAccess;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class StaffDepartmentAccessRepositoryImpl implements StaffDepartmentAccessRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public int clearGrantedBy(Long userId) {
        UpdateResult res = mongoTemplate.updateMulti(
                Query.query(Criteria.where("grantedById").is(userId)),
                new Update().unset("grantedById").unset("grantedBy"),
                StaffDepartmentAccess.class
        );
        return (int) res.getModifiedCount();
    }
}
