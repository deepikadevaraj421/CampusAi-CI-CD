package com.campusone.repository;

import com.campusone.entity.CampusEvent;
import com.campusone.entity.User;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class CampusEventRepositoryImpl implements CampusEventRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public List<CampusEvent> findUpcoming(Long deptId, LocalDateTime from) {
        List<Criteria> criteria = new ArrayList<>();
        if (deptId != null) {
            criteria.add(new Criteria().orOperator(
                    Criteria.where("departmentId").isNull(),
                    Criteria.where("departmentId").is(deptId)
            ));
        }
        criteria.add(Criteria.where("eventDate").gte(from));
        Query query = new Query(new Criteria().andOperator(criteria.toArray(Criteria[]::new)))
                .with(Sort.by(Sort.Direction.ASC, "eventDate"));
        return mongoTemplate.find(query, CampusEvent.class);
    }

    @Override
    public void reassignCreatedBy(Long userId, User admin) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("createdById").is(userId)),
                new Update().set("createdById", admin.getId()).set("createdBy", admin.getId()),
                CampusEvent.class
        );
    }
}
