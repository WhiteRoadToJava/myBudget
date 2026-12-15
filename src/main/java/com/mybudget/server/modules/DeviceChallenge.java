package com.mybudget.server.modules;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// A sign-in from a new device waiting for the 6-digit code sent by email.
// challengeId goes to the page; only the SHA-256 of the code is kept.
@Data
@Document(collection = "device_challenges")
public class DeviceChallenge {
    @Id
    private String id;

    private String challengeId;
    private String username;
    private String codeHash;
    private int attempts;
    private String deviceName;
    private String ip;
    private String language;
    private Instant createdAt;
    private Instant sentAt;
    private Instant expiresAt;
    private Instant usedAt;
}