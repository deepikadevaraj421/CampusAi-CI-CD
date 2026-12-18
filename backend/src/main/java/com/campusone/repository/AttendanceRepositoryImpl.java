package com.campusone.repository;

import com.campusone.entity.Attendance;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class AttendanceRepositoryImpl implements AttendanceRepositoryCustom {
    private final MongoTemplate mongoTemplate;

    @Override
    public List<Object[]> countByStatusForStudent(Long studentId) {
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("studentId").is(studentId)),
                Aggregation.group("status").count().as("cnt")
        );
        AggregationResults<Document> results = mongoTemplate.aggregate(agg, Attendance.class, Document.class);
        return results.getMappedResults().stream()
                .map(d -> {
                    Object cntObj = d.get("cnt");
                    long cnt = cntObj instanceof Number n ? n.longValue() : 0L;
                    return new Object[]{d.get("_id"), cnt};
                })
                .toList();
    }

    @Override
    public void clearMarkedBy(Long userId) {
        mongoTemplate.updateMulti(
                Query.query(Criteria.where("markedById").is(userId)),
                new Update().unset("markedById").unset("markedBy"),
                Attendance.class
        );
    }
}
