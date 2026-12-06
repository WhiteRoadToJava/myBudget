package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// One device (browser or installed app) that gets the user's notifications on the phone.
// endpoint is unique: a device belongs to the last user who turned it on there.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "push_subscriptions")
public class PushSubscription {
    @Id
    private String id;
    private String userId;
    private String endpoint;
    // the browser's keys for the encryption (base64url)
    private String p256dh;
    private String auth;
    private Instant createdAt;
}
