package com.mybudget.server.config;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.VerificationToken;
import com.mybudget.server.util.Emails;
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

import java.util.List;

// Once at start-up: accounts saved before emails were made small-letter get their email in
// small letters, so they can still log in now that every request is changed to small letters.
// Their open activation/reset links are moved with them. Two accounts that differ only in
// capital letters are left as they are and logged, for the admin to sort out.
// Runs every start; when every email is already small-letter it changes nothing.
@Component
public class LowercaseEmailsMigration implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(LowercaseEmailsMigration.class);

    private final MongoTemplate mongoTemplate;

    public LowercaseEmailsMigration(@Qualifier("mongoTemplate") MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        Query onlyUsername = new Query();
        onlyUsername.fields().include("username");
        List<String> usernames = mongoTemplate.find(onlyUsername, User.class).stream()
                .map(User::getUsername).toList();

        Emails.Plan plan = Emails.plan(usernames);
        plan.renames().forEach((from, to) -> {
            mongoTemplate.updateFirst(new Query(Criteria.where("username").is(from)),
                    new Update().set("username", to), User.class);
            mongoTemplate.updateMulti(new Query(Criteria.where("username").is(from)),
                    new Update().set("username", to), VerificationToken.class);
        });
        if (!plan.renames().isEmpty()) {
            log.info("Emails changed to small letters: {} account(s)", plan.renames().size());
        }
        plan.conflicts().forEach(u ->
                log.warn("Email {} not changed: another account already uses it in small letters", u));
    }
}