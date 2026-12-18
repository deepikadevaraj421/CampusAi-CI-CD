package com.campusone.service;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {
    private final MongoDatabaseFactory mongoDatabaseFactory;

    public long nextId(String seqName) {
        MongoCollection<Document> counters = mongoDatabaseFactory.getMongoDatabase().getCollection("counters");
        Document updated = counters.findOneAndUpdate(
                Filters.eq("_id", seqName),
                Updates.inc("seq", 1L),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
        if (updated == null || updated.get("seq") == null) {
            return 1L;
        }
        return ((Number) updated.get("seq")).longValue();
    }

    public void ensureMinimum(String seqName, long minValue) {
        MongoCollection<Document> counters = mongoDatabaseFactory.getMongoDatabase().getCollection("counters");
        counters.findOneAndUpdate(
                Filters.eq("_id", seqName),
                Updates.max("seq", minValue),
                new FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER)
        );
    }
}
