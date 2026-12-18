package com.campusone.repository;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;

@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public Page<User> search(Role role, String search, Long departmentId, AccountStatus status, Pageable pageable) {
        List<Criteria> criteria = new ArrayList<>();
        if (role != null) {
            criteria.add(Criteria.where("role").is(role));
        }
        if (status != null) {
            criteria.add(Criteria.where("accountStatus").is(status));
        }
        if (departmentId != null) {
            criteria.add(Criteria.where("departmentId").is(departmentId));
        }
        if (search != null && !search.isBlank()) {
            String escaped = Pattern.quote(search.trim());
            criteria.add(new Criteria().orOperator(
                    Criteria.where("name").regex(escaped, "i"),
                    Criteria.where("email").regex(escaped, "i")
            ));
        }
        Query query = new Query();
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(Criteria[]::new)));
        }
        long total = mongoTemplate.count(query, User.class);
        query.with(pageable);
        List<User> list = mongoTemplate.find(query, User.class);
        return PageableExecutionUtils.getPage(list, pageable, () -> total);
    }
}
