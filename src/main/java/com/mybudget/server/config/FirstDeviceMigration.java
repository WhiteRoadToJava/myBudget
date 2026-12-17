package com.mybudget.server.config;

import com.mybudget.server.modules.TrustedDevice;
import com.mybudget.server.modules.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

// Once at start-up: accounts that already have a trusted device get firstDeviceTrustedAt, so
// their sign-in after "sign out every device" still needs the email code (only an account that
// never trusted a device skips it). Runs every start; when every such account has the date it
// changes nothing.
@Component
public class FirstDeviceMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(FirstDeviceMigration.class);

    private final MongoTemplate mongoTemplate;

    public FirstDeviceMigration(@Qualifier("mongoTemplate") MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> withDevices = mongoTemplate.findDistinct(new Query(), "username", TrustedDevice.class, String.class);
        if (withDevices.isEmpty()) return;
        long changed = mongoTemplate.updateMulti(
                new Query(Criteria.where("username").in(withDevices).and("firstDeviceTrustedAt").is(null)),
                new Update().set("firstDeviceTrustedAt", Instant.now()),
                User.class).getModifiedCount();
        if (changed > 0) log.info("First trusted device recorded for {} account(s)", changed);
    }
}