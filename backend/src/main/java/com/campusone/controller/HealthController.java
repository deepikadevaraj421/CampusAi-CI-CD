package com.campusone.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {
    private final MongoTemplate mongoTemplate;

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        try {
            Document res = mongoTemplate.executeCommand(new Document("ping", 1));
            boolean ok = res != null && Double.valueOf(1.0).equals(
                    res.get("ok") instanceof Number n ? n.doubleValue() : null);
            if (ok) {
                body.put("status", "UP");
                body.put("database", "MongoDB Atlas");
                return ResponseEntity.ok(body);
            }
        } catch (Exception ex) {
            body.put("status", "DOWN");
            body.put("error", ex.getClass().getSimpleName());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
        body.put("status", "DOWN");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }
}
