package com.campusone.repository;

import com.campusone.entity.RefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class RefreshTokenRepositoryImpl implements RefreshTokenRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public void revokeAllByUserId(Long userId) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("userId").is(userId).and("revoked").is(false)),
                new Update().set("revoked", true),
                RefreshToken.class
        );
    }
}
