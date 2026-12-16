package com.mybudget.server.modules.project;

import com.mybudget.server.modules.User;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

// An invitation of a project's worker to MyBudget (phase 5B), sent by the owner as a WhatsApp link.
// Only the SHA-256 of the token is kept; it works once, for 7 days, and a newer invitation of the
// same worker replaces it.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "worker_invites")
public class WorkerInvite {
    @Id
    private String id;
    // the owner of the project
    @DBRef
    private User user;
    private String projectId;
    private String workerId;
    @Indexed(unique = true)
    private String tokenHash;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant usedAt;
}