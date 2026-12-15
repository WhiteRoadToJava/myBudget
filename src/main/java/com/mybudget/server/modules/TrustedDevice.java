package com.mybudget.server.modules;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// A browser the user approved with a code: it signs in with the password alone.
// The browser keeps a random value in the HttpOnly cookie "device"; only its SHA-256 is here.
@Data
@Document(collection = "trusted_devices")
public class TrustedDevice {
    @Id
    private String id;

    private String username;
    private String deviceTokenHash;
    // "Chrome on Windows", from the User-Agent, for the future "my devices" page
    private String name;
    private String lastIp;
    private Instant createdAt;
    private Instant lastUsedAt;
}