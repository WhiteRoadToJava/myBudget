package com.mybudget.server.services.auth;

import com.mybudget.server.modules.DeviceChallenge;
import com.mybudget.server.modules.TrustedDevice;
import com.mybudget.server.modules.User;
import com.mybudget.server.services.mail.EmailService;
import com.mybudget.server.services.mail.EmailTemplates;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

// New devices: a sign-in from a browser the user never approved needs a 6-digit code sent
// by email. After the code the browser is trusted (cookie "device", one year).
@Service
public class TrustedDeviceService {
    public static final Duration DEVICE_LIFETIME = Duration.ofDays(365);

    private final MongoTemplate mongoTemplate;
    private final EmailService emailService;
    private final EmailTemplates emailTemplates;

    public TrustedDeviceService(@Qualifier("mongoTemplate") MongoTemplate mongoTemplate,
                                EmailService emailService, EmailTemplates emailTemplates) {
        this.mongoTemplate = mongoTemplate;
        this.emailService = emailService;
        this.emailTemplates = emailTemplates;
    }
    // the id of the trusted device of this browser's cookie, when it is the user's (and notes
    // the visit); null when this browser is not trusted for the user
    public String findTrusted(String username, String rawDevice, String ip) {
        if (rawDevice == null || rawDevice.isBlank()) return null;
        TrustedDevice device = mongoTemplate.findAndModify(
                new Query(Criteria.where("deviceTokenHash").is(RefreshTokenRules.hash(rawDevice)).and("username").is(username)),
                new Update().set("lastUsedAt", Instant.now()).set("lastIp", ip),
                TrustedDevice.class);
        return device == null ? null : device.getId();
    }

    public long count(String username) {
        return mongoTemplate.count(new Query(Criteria.where("username").is(username)), TrustedDevice.class);
    }

    // the user's devices, the one used last first
    public java.util.List<TrustedDevice> list(String username) {
        Query query = new Query(Criteria.where("username").is(username))
                .with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "lastUsedAt"));
        return mongoTemplate.find(query, TrustedDevice.class);
    }

    // this device is no longer trusted (the next sign-in there needs a code again)
    public boolean forget(String username, String deviceId) {
        return mongoTemplate.remove(
                new Query(Criteria.where("id").is(deviceId).and("username").is(username)),
                TrustedDevice.class).getDeletedCount() > 0;
    }

    // every device but this one (keepDeviceId null: all of them)
    public void forgetAllExcept(String username, String keepDeviceId) {
        Criteria criteria = Criteria.where("username").is(username);
        if (keepDeviceId != null) criteria = criteria.and("id").ne(keepDeviceId);
        mongoTemplate.remove(new Query(criteria), TrustedDevice.class);
    }

    // the new device's id and the raw value for its cookie
    public Trusted trust(String username, String userAgent, String ip) {
        String raw = RefreshTokenRules.newRawToken();
        Instant now = Instant.now();
        TrustedDevice device = new TrustedDevice();
        device.setUsername(username);
        device.setDeviceTokenHash(RefreshTokenRules.hash(raw));
        device.setName(DeviceRules.deviceName(userAgent));
        device.setLastIp(ip);
        device.setCreatedAt(now);
        device.setLastUsedAt(now);
        mongoTemplate.insert(device);
        // from now on, a sign-in without a trusted device needs the email code
        mongoTemplate.updateFirst(
                new Query(Criteria.where("username").is(username).and("firstDeviceTrustedAt").is(null)),
                new Update().set("firstDeviceTrustedAt", now), User.class);
        return new Trusted(device.getId(), raw);
    }

    public record Trusted(String id, String raw) {
    }

    // sends the code; the challengeId goes to the page
    public String startChallenge(User user, String userAgent, String ip, String language) {
        String code = DeviceRules.newCode();
        Instant now = Instant.now();
        DeviceChallenge challenge = new DeviceChallenge();
        challenge.setChallengeId(UUID.randomUUID().toString());
        challenge.setUsername(user.getUsername());
        challenge.setCodeHash(RefreshTokenRules.hash(code));
        challenge.setDeviceName(DeviceRules.deviceName(userAgent));
        challenge.setIp(ip);
        challenge.setLanguage(language);
        challenge.setCreatedAt(now);
        challenge.setSentAt(now);
        challenge.setExpiresAt(now.plus(DeviceRules.CODE_LIFETIME));
        mongoTemplate.insert(challenge);
        send(user, challenge, code);
        return challenge.getChallengeId();
    }

    // the username when the code is right; the challenge can't be used again
    public String verify(String challengeId, String code) {
        DeviceChallenge challenge = find(challengeId);
        DeviceRules.CodeCheck check = DeviceRules.check(challenge, code, Instant.now());
        if (check == DeviceRules.CodeCheck.WRONG) {
            mongoTemplate.updateFirst(byChallenge(challengeId), new Update().inc("attempts", 1), DeviceChallenge.class);
        }
        if (check != DeviceRules.CodeCheck.OK) throw new DeviceCodeException(check);
        DeviceChallenge used = mongoTemplate.findAndModify(
                new Query(Criteria.where("challengeId").is(challengeId).and("usedAt").is(null)),
                new Update().set("usedAt", Instant.now()),
                DeviceChallenge.class);
        if (used == null) throw new DeviceCodeException(DeviceRules.CodeCheck.EXPIRED);
        return used.getUsername();
    }

    // a new code for the same sign-in, at most once a minute; false when too soon
    public boolean resend(String challengeId, java.util.function.Function<String, User> userOf) {
        DeviceChallenge challenge = find(challengeId);
        Instant now = Instant.now();
        if (DeviceRules.check(challenge, null, now) == DeviceRules.CodeCheck.EXPIRED) {
            throw new DeviceCodeException(DeviceRules.CodeCheck.EXPIRED);
        }
        if (!DeviceRules.canResend(challenge, now)) return false;
        String code = DeviceRules.newCode();
        mongoTemplate.updateFirst(byChallenge(challengeId),
                new Update().set("codeHash", RefreshTokenRules.hash(code)).set("sentAt", now).set("attempts", 0)
                        .set("expiresAt", now.plus(DeviceRules.CODE_LIFETIME)),
                DeviceChallenge.class);
        send(userOf.apply(challenge.getUsername()), challenge, code);
        return true;
    }

    private void send(User user, DeviceChallenge challenge, String code) {
        EmailTemplates.Mail mail = emailTemplates.deviceCode(challenge.getLanguage(), user.getFirstName(),
                code, challenge.getDeviceName());
        emailService.send(user.getUsername(), mail.subject(), mail.html());
    }

    private DeviceChallenge find(String challengeId) {
        return challengeId == null ? null : mongoTemplate.findOne(byChallenge(challengeId), DeviceChallenge.class);
    }

    private static Query byChallenge(String challengeId) {
        return new Query(Criteria.where("challengeId").is(challengeId));
    }

    public static class DeviceCodeException extends RuntimeException {
        private final DeviceRules.CodeCheck reason;

        public DeviceCodeException(DeviceRules.CodeCheck reason) {
            super("Device code " + reason);
            this.reason = reason;
        }

        public DeviceRules.CodeCheck getReason() {
            return reason;
        }
    }
}