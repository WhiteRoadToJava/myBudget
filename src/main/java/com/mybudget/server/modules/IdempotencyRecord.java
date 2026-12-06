package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// One request sent with an Idempotency-Key (the app's offline queue): the same key again
// gets the first answer back instead of a second income, expense or transfer.
// id = username + "|" + key. Deleted by MongoDB 30 days after createdAt.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "idempotency_keys")
public class IdempotencyRecord {
    public static final String PENDING = "PENDING";
    public static final String DONE = "DONE";

    @Id
    private String id;
    private String username;
    private String status;
    private int httpStatus;
    private String body;
    private String contentType;
    private Instant createdAt;
}
