package com.mybudget.server.services.auth;

import com.mybudget.server.modules.RefreshToken;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

// Refresh tokens: given at login in an HttpOnly cookie, used once each to get a new
// access token (and a new refresh token), revoked at logout and when the password changes.
@Service
public class RefreshTokenService {
    private final MongoTemplate mongoTemplate;
    private final Duration lifetime;

    public RefreshTokenService(@Qualifier("mongoTemplate") MongoTemplate mongoTemplate,
                               @Value("${app.auth.refresh-days:30}") long refreshDays) {
        this.mongoTemplate = mongoTemplate;
        this.lifetime = Duration.ofDays(refreshDays);
    }

    public Duration lifetime() {
        return lifetime;
    }

    // the new token's raw value, for the cookie (a new login: a new family)
    public String issue(String username, String userAgent) {
        return issue(username, UUID.randomUUID().toString(), userAgent);
    }

    // the user of a valid token and its replacement; throws when it can't be used
    public Rotation rotate(String raw, String userAgent, java.util.function.Function<String, Instant> passwordChangedAt) {
        Instant now = Instant.now();
        RefreshToken token = raw == null || raw.isBlank() ? null
                : mongoTemplate.findOne(byHash(raw), RefreshToken.class);
        Instant changed = token == null ? null : passwordChangedAt.apply(token.getUsername());
        RefreshTokenRules.Check check = RefreshTokenRules.check(token, now, changed);
        if (check == RefreshTokenRules.Check.REUSED) {
            revokeFamily(token.getFamilyId(), now);
        }
        if (check != RefreshTokenRules.Check.VALID) {
            throw new InvalidRefreshTokenException(check);
        }
        // revoke only if still not revoked: two requests with the same token give one new token
        RefreshToken used = mongoTemplate.findAndModify(
                new Query(Criteria.where("id").is(token.getId()).and("revokedAt").is(null)),
                new Update().set("revokedAt", now),
                RefreshToken.class);
        if (used == null) {
            throw new InvalidRefreshTokenException(RefreshTokenRules.Check.JUST_REPLACED);
        }
        return new Rotation(token.getUsername(),
                issue(token.getUsername(), token.getFamilyId(), userAgent, token.getDeviceId()), token.getDeviceId());    }
    // true when the raw token is this user's and not expired (even if already replaced):
    // the browser signed in as this user before
    public boolean belongsTo(String raw, String username) {
        if (raw == null || raw.isBlank()) return false;
        return mongoTemplate.exists(
                byHash(raw).addCriteria(Criteria.where("username").is(username).and("expiresAt").gt(Instant.now())),
                RefreshToken.class);
    }

    // logout: this login ends (the whole family, so an older copy can't be used either)
    public void revoke(String raw) {
        if (raw == null || raw.isBlank()) return;
        RefreshToken token = mongoTemplate.findOne(byHash(raw), RefreshToken.class);
        if (token != null) revokeFamily(token.getFamilyId(), Instant.now());
    }

    // password changed or reset, account disabled: every login of the user ends
    public void revokeAll(String username) {
        mongoTemplate.updateMulti(
                new Query(Criteria.where("username").is(username).and("revokedAt").is(null)),
                new Update().set("revokedAt", Instant.now()),
                RefreshToken.class);
    }

    // a login from before devices were known gets its device
    public void attachDevice(String raw, String deviceId) {
        mongoTemplate.updateFirst(byHash(raw), new Update().set("deviceId", deviceId), RefreshToken.class);
    }

    // the login of this cookie (null when unknown), to keep it when the others end
    public String familyOf(String raw) {
        if (raw == null || raw.isBlank()) return null;
        RefreshToken token = mongoTemplate.findOne(byHash(raw), RefreshToken.class);
        return token == null ? null : token.getFamilyId();
    }

    // a device was signed out: its logins end
    public void revokeDevice(String username, String deviceId) {
        mongoTemplate.updateMulti(
                new Query(Criteria.where("username").is(username).and("deviceId").is(deviceId).and("revokedAt").is(null)),
                new Update().set("revokedAt", Instant.now()),
                RefreshToken.class);
    }

    // every login of the user ends but this one (keepFamily null: all of them)
    public void revokeAllExcept(String username, String keepFamily) {
        Criteria criteria = Criteria.where("username").is(username).and("revokedAt").is(null);
        if (keepFamily != null) criteria = criteria.and("familyId").ne(keepFamily);
        mongoTemplate.updateMulti(new Query(criteria), new Update().set("revokedAt", Instant.now()), RefreshToken.class);
    }

    private String issue(String username, String familyId, String userAgent, String deviceId)  {
        String raw = RefreshTokenRules.newRawToken();
        Instant now = Instant.now();
        RefreshToken token = new RefreshToken();
        token.setTokenHash(RefreshTokenRules.hash(raw));
        token.setUsername(username);
        token.setFamilyId(familyId);
        token.setDeviceId(deviceId);
        token.setUserAgent(userAgent == null ? null : userAgent.substring(0, Math.min(userAgent.length(), 300)));
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(lifetime));
        mongoTemplate.insert(token);
        return raw;
    }


    // the new token's raw value, for the cookie (a new login: a new family)
    public String issue(String username, String userAgent, String deviceId) {
        return issue(username, UUID.randomUUID().toString(), userAgent, deviceId);
    }

    private void revokeFamily(String familyId, Instant now) {
        mongoTemplate.updateMulti(
                new Query(Criteria.where("familyId").is(familyId).and("revokedAt").is(null)),
                new Update().set("revokedAt", now),
                RefreshToken.class);
    }

    private static Query byHash(String raw) {
        return new Query(Criteria.where("tokenHash").is(RefreshTokenRules.hash(raw)));
    }

    public record Rotation(String username, String raw, String deviceId) {
    }

    public static class InvalidRefreshTokenException extends RuntimeException {
        private final RefreshTokenRules.Check reason;

        public InvalidRefreshTokenException(RefreshTokenRules.Check reason) {
            super("Refresh token " + reason);
            this.reason = reason;
        }

        public RefreshTokenRules.Check getReason() {
            return reason;
        }
    }
}