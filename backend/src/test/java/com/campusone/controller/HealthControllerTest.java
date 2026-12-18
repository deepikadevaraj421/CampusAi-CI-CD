package com.campusone.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class HealthControllerTest {

    @Test
    void returnsUpWhenMongoPingSucceeds() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(mongo.executeCommand(new Document("ping", 1))).thenReturn(new Document("ok", 1.0));

        HealthController controller = new HealthController(mongo);
        ResponseEntity<Map<String, Object>> resp = controller.health();

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("UP", resp.getBody().get("status"));
    }

    @Test
    void returnsServiceUnavailableWhenMongoFails() {
        MongoTemplate mongo = mock(MongoTemplate.class);
        when(mongo.executeCommand(new Document("ping", 1))).thenThrow(new RuntimeException("unreachable"));

        HealthController controller = new HealthController(mongo);
        ResponseEntity<Map<String, Object>> resp = controller.health();

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resp.getStatusCode());
        assertEquals("DOWN", resp.getBody().get("status"));
    }
}
