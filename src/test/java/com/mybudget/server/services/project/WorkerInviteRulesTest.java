package com.mybudget.server.services.project;

import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerInvite;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class WorkerInviteRulesTest {
    private static final Instant NOW = Instant.parse("2026-12-15T12:00:00Z");

    private static WorkerInvite invite(Instant expiresAt, Instant usedAt) {
        WorkerInvite invite = new WorkerInvite();
        invite.setExpiresAt(expiresAt);
        invite.setUsedAt(usedAt);
        return invite;
    }

    private static ProjectWorker worker(String userId) {
        ProjectWorker w = new ProjectWorker("w1", "Ahmad", null, "DAILY", "USD", 20.0, null, null, null, null, new ArrayList<>());
        w.setUserId(userId);
        return w;
    }

    @Test
    void aFreshInvitationOfAFreeWorkerIsValid() {
        assertEquals(WorkerInviteRules.Check.VALID,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), null), worker(null), "owner", "me", NOW));
    }

    @Test
    void unknownUsedOrExpiredIsInvalid() {
        assertEquals(WorkerInviteRules.Check.INVALID, WorkerInviteRules.check(null, worker(null), "owner", "me", NOW));
        assertEquals(WorkerInviteRules.Check.INVALID,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), NOW), worker(null), "owner", "me", NOW));
        assertEquals(WorkerInviteRules.Check.INVALID,
                WorkerInviteRules.check(invite(NOW, null), worker(null), "owner", "me", NOW));
        // the worker was removed from the project
        assertEquals(WorkerInviteRules.Check.INVALID,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), null), null, "owner", "me", NOW));
    }

    @Test
    void theOwnerCannotBeHisOwnWorker() {
        assertEquals(WorkerInviteRules.Check.OWN_PROJECT,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), null), worker(null), "me", "me", NOW));
    }

    @Test
    void aWorkerLinkedToAnotherAccountIsRefused() {
        assertEquals(WorkerInviteRules.Check.LINKED_TO_OTHER,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), null), worker("other"), "owner", "me", NOW));
        assertEquals(WorkerInviteRules.Check.ALREADY_YOURS,
                WorkerInviteRules.check(invite(NOW.plusSeconds(60), null), worker("me"), "owner", "me", NOW));
    }

    @Test
    void tokensAreRandomAndOnlyTheirHashIsKept() {
        String a = WorkerInviteRules.newRawToken();
        String b = WorkerInviteRules.newRawToken();
        assertNotEquals(a, b);
        assertEquals(64, WorkerInviteRules.hash(a).length());
        assertEquals(WorkerInviteRules.hash(a), WorkerInviteRules.hash(" " + a + " "));
    }
}