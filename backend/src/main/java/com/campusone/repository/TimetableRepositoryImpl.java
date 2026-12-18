package com.campusone.repository;

import com.campusone.entity.TimetableEntry;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class TimetableRepositoryImpl implements TimetableRepositoryCustom {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final MongoTemplate mongoTemplate;

    @Override
    public void deleteByDepartmentSemesterSection(Long deptId, Integer semester, String section) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("departmentId").is(deptId));
        if (semester != null) {
            criteria.add(Criteria.where("semester").is(semester));
        }
        if (section == null) {
            criteria.add(Criteria.where("section").isNull());
        } else {
            criteria.add(Criteria.where("section").is(section));
        }
        mongoTemplate.remove(new Query(new Criteria().andOperator(criteria.toArray(Criteria[]::new))), TimetableEntry.class);
    }

    @Override
    public long countOverlapping(Long deptId, Integer semester, String section, String day, LocalTime start, LocalTime end, Long excludeId) {
        List<Criteria> criteria = new ArrayList<>();
        criteria.add(Criteria.where("departmentId").is(deptId));
        criteria.add(Criteria.where("semester").is(semester));
        if (section == null) {
            criteria.add(Criteria.where("section").isNull());
        } else {
            criteria.add(Criteria.where("section").is(section));
        }
        criteria.add(Criteria.where("dayOfWeek").is(day));
        criteria.add(Criteria.where("startTime").lt(end.format(TIME_FMT)));
        criteria.add(Criteria.where("endTime").gt(start.format(TIME_FMT)));
        if (excludeId != null) {
            criteria.add(Criteria.where("_id").ne(excludeId));
        }
        return mongoTemplate.count(new Query(new Criteria().andOperator(criteria.toArray(Criteria[]::new))), TimetableEntry.class);
    }

    @Override
    public void clearFacultyReferences(Long userId) {
        Query q = new Query(new Criteria().orOperator(
                Criteria.where("facultyId").is(userId),
                Criteria.where("substituteFacultyId").is(userId)
        ));
        Update u = new Update()
                .unset("facultyId").unset("faculty")
                .unset("substituteFacultyId").unset("substituteFaculty");
        mongoTemplate.updateMulti(q, u, TimetableEntry.class);
    }
}
