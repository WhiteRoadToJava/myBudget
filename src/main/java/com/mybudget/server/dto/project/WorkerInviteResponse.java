package com.mybudget.server.dto.project;

import java.time.Instant;

// The new invitation of a worker: the raw token (shown once, for the link) and when it ends
public record WorkerInviteResponse(String token, Instant expiresAt) {
}