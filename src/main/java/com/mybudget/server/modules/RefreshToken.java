package com.mybudget.server.modules;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// One refresh token: it gets a new short access token without the password.
// Only the SHA-256 of the token is kept. All the tokens of one login share a familyId:
// each refresh revokes the used token and gives a new one in the same family.
@Data
@Document(collection = "refresh_tokens")
public class RefreshToken {
    @Id
    private String id;

    private String tokenHash;
    private String username;
    private String familyId;
    // the trusted device this login belongs to: signing that device out ends the login
    private String deviceId;
    // the browser that signed in, for the future "my devices" page
    private String userAgent;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant revokedAt;
}