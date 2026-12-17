package com.mybudget.server.services.project;

import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerInvite;
import com.mybudget.server.services.auth.RefreshTokenRules;

import java.time.Duration;
import java.time.Instant;

// The rules of a worker's invitation, without the database (so they can be tested alone).
public final class WorkerInviteRules {
    public static final Duration VALID_FOR = Duration.ofDays(7);

    public enum Check {
        VALID,
        // unknown, used or expired: the owner sends a new one
        INVALID,
        // the owner opened his own link
        OWN_PROJECT,
        // the worker already uses another account: the owner unlinks it first
        LINKED_TO_OTHER,
        // this account is already this worker: accepting again changes nothing
        ALREADY_YOURS
    }

    private WorkerInviteRules() {
    }

    public static String newRawToken() {
        return RefreshTokenRules.newRawToken();
    }

    public static String hash(String raw) {
        return RefreshTokenRules.hash(raw == null ? "" : raw.trim());
    }

    // invite: null = unknown token; worker: null = no longer in the project
    public static Check check(WorkerInvite invite, ProjectWorker worker, String ownerId, String userId, Instant now) {
        if (invite == null || worker == null || invite.getUsedAt() != null
                || invite.getExpiresAt() == null || !invite.getExpiresAt().isAfter(now)) {
            return Check.INVALID;
        }
        if (ownerId != null && ownerId.equals(userId)) return Check.OWN_PROJECT;
        if (worker.getUserId() == null) return Check.VALID;
        return worker.getUserId().equals(userId) ? Check.ALREADY_YOURS : Check.LINKED_TO_OTHER;
    }
}