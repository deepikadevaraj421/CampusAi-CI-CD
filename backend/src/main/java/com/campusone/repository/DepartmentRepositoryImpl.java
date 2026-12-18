package com.campusone.repository;

import com.campusone.entity.Department;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class DepartmentRepositoryImpl implements DepartmentRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public int clearHod(Long userId) {
        UpdateResult res = mongoTemplate.updateMulti(
                Query.query(Criteria.where("hodId").is(userId)),
                new Update().unset("hodId"),
                Department.class
        );
        return (int) res.getModifiedCount();
    }
}
