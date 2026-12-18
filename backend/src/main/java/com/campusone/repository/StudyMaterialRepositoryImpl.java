package com.campusone.repository;

import com.campusone.entity.StudyMaterial;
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
public class StudyMaterialRepositoryImpl implements StudyMaterialRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public List<StudyMaterial> findVisible(Long deptId, Integer semester) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("active").is(true));
        criteria.add(Criteria.where("departmentId").is(deptId));
        if (semester != null) {
            criteria.add(Criteria.where("semester").is(semester));
        }
        Query query = new Query(new Criteria().andOperator(criteria.toArray(Criteria[]::new)))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"));
        return mongoTemplate.find(query, StudyMaterial.class);
    }

    @Override
    public void reassignUploadedBy(Long userId, User admin) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("uploadedById").is(userId)),
                new Update().set("uploadedById", admin.getId()).set("uploadedBy", admin.getId()),
                StudyMaterial.class
        );
    }
}
