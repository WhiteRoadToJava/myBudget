package com.mybudget.server.config;

import com.mybudget.server.modules.*;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@Component
public class MongoIndexInitializer {
    private static final Logger log = LoggerFactory.getLogger(MongoIndexInitializer.class);

    private final MongoTemplate mongoTemplate;

    public MongoIndexInitializer(@Qualifier("mongoTemplate") MongoTemplate mongoTemplate){
        this.mongoTemplate = mongoTemplate;
    }

    @PostConstruct
    public void createIndexes() {
        ensure(VerificationToken.class, new Index().on("tokenHash", Sort.Direction.ASC).unique());
        // TTL index: MongoDB deletes a token ducumet once expiresAt has passed
        ensure(VerificationToken.class, new Index().on("expiresAt", Sort.Direction.ASC).expire(0));
        ensure(VerificationToken.class, new Index().on("username", Sort.Direction.ASC).on("type", Sort.Direction.ASC));
        // prevents duplicate registrations of the same email
        ensure(User.class, new Index().on("username", Sort.Direction.ASC).unique());
        // notifications: the user's list newest first, once a day per thing, deleted after 90 days
        ensure(Notification.class, new Index().on("userId", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC));
        ensure(Notification.class, new Index().on("key", Sort.Direction.ASC).unique());
        ensure(Notification.class, new Index().on("createdAt", Sort.Direction.ASC).expire(90, java.util.concurrent.TimeUnit.DAYS));
        // the answers to the offline queue's requests: kept 30 days, the user's are deleted with them
        ensure(IdempotencyRecord.class, new Index().on("createdAt", Sort.Direction.ASC).expire(30, java.util.concurrent.TimeUnit.DAYS));
        ensure(IdempotencyRecord.class, new Index().on("username", Sort.Direction.ASC));
        // the devices that get notifications on the phone: one per endpoint, found by user
        ensure(PushSubscription.class, new Index().on("endpoint", Sort.Direction.ASC).unique());
        ensure(PushSubscription.class, new Index().on("userId", Sort.Direction.ASC));
        // refresh tokens: found by their hash, ended by login (family) or by user, deleted when expired
        ensure(RefreshToken.class, new Index().on("tokenHash", Sort.Direction.ASC).unique());
        ensure(RefreshToken.class, new Index().on("familyId", Sort.Direction.ASC));
        ensure(RefreshToken.class, new Index().on("username", Sort.Direction.ASC));
        ensure(RefreshToken.class, new Index().on("expiresAt", Sort.Direction.ASC).expire(0));
        // trusted browsers: found by their cookie's hash; deleted a year after the last use
        ensure(TrustedDevice.class, new Index().on("deviceTokenHash", Sort.Direction.ASC).unique());
        ensure(TrustedDevice.class, new Index().on("username", Sort.Direction.ASC));
        ensure(TrustedDevice.class, new Index().on("lastUsedAt", Sort.Direction.ASC).expire(365, java.util.concurrent.TimeUnit.DAYS));
        // new-device codes: found by challengeId, deleted when expired
        ensure(DeviceChallenge.class, new Index().on("challengeId", Sort.Direction.ASC).unique());
        ensure(DeviceChallenge.class, new Index().on("expiresAt", Sort.Direction.ASC).expire(0));
        // the workers' days: one row per worker and day
        ensure(com.mybudget.server.modules.project.ProjectAttendance.class, new Index().on("projectId", Sort.Direction.ASC)
                .on("workerId", Sort.Direction.ASC).on("date", Sort.Direction.ASC).unique());
        // a worker's thread with the project, oldest first
        ensure(com.mybudget.server.modules.project.ProjectMessage.class, new Index().on("projectId", Sort.Direction.ASC)
                .on("workerId", Sort.Direction.ASC).on("createdAt", Sort.Direction.ASC));
        // "My work": the projects where an account is a worker
        ensure(com.mybudget.server.modules.project.Project.class, new Index().on("workers.userId", Sort.Direction.ASC).sparse());
        ensure(com.mybudget.server.modules.project.WorkerInvite.class, new Index().on("tokenHash", Sort.Direction.ASC).unique());
    }

    private void ensure(Class<?> type, Index index){
        try {
            mongoTemplate.indexOps(type).ensureIndex(index);
        } catch (Exception e){
            log.warn("Could not create index {} on {}: {}", index.getIndexKeys(), type.getSimpleName(), e.getMessage());        }
    }
}
