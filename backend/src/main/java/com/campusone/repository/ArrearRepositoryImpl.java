package com.campusone.repository;

import com.campusone.entity.Arrear;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;

@RequiredArgsConstructor
public class ArrearRepositoryImpl implements ArrearRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public List<Object[]> activeArrearsBySubject() {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("status").is(Arrear.Status.ACTIVE.name())),
                Aggregation.group("subjectId").count().as("cnt")
        );
        AggregationResults<Document> results = mongoTemplate.aggregate(agg, Arrear.class, Document.class);
        return results.getMappedResults().stream()
                .filter(d -> d.get("_id") != null)
                .map(d -> {
                    long subjId = ((Number) d.get("_id")).longValue();
                    long cnt = ((Number) d.get("cnt")).longValue();
                    return new Object[]{subjId, cnt};
                })
                .toList();
    }
}
