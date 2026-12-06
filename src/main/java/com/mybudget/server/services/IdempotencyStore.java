package com.mybudget.server.services;

import com.mybudget.server.modules.IdempotencyRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.Instant;

// The answers given to requests with an Idempotency-Key (see IdempotencyFilter)
@Component
@RequiredArgsConstructor
public class IdempotencyStore {
    private final MongoTemplate mongoTemplate;

    public IdempotencyRecord find(String id) {
        return mongoTemplate.findById(id, IdempotencyRecord.class);
    }

    // true: this request runs; false: the same key is already running or done
    public boolean start(String id, String username) {
        IdempotencyRecord record = new IdempotencyRecord();
        record.setId(id);
        record.setUsername(username);
        record.setStatus(IdempotencyRecord.PENDING);
        record.setCreatedAt(Instant.now());
        try {
            mongoTemplate.insert(record);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    public void finish(String id, int httpStatus, String body, String contentType) {
        IdempotencyRecord record = find(id);
        if (record == null) return;
        record.setStatus(IdempotencyRecord.DONE);
        record.setHttpStatus(httpStatus);
        record.setBody(body);
        record.setContentType(contentType);
        mongoTemplate.save(record);
    }

    // the request did not succeed: the same key may be sent again
    public void forget(String id) {
        mongoTemplate.remove(new Query(Criteria.where("_id").is(id)), IdempotencyRecord.class);
    }
}
