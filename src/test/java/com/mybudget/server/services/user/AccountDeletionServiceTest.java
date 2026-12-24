package com.mybudget.server.services.user;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.Role;
import com.mybudget.server.services.admin.UserDeletionService;
import com.mybudget.server.services.user.AccountDeletionService.Result;
import com.mybudget.server.util.LoginAttempts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountDeletionServiceTest {

    private UserDeletionService deletion;
    private AccountDeletionService service;
    private User user;

    @BeforeEach
    void setUp() {
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(encoder.matches("right", "hash")).thenReturn(true);
        deletion = mock(UserDeletionService.class);
        service = new AccountDeletionService(encoder, deletion);

        user = new User();
        user.setId("u1");
        user.setUsername("ali@x.com");
        user.setPassword("hash");
        user.setRoles(Set.of(Role.USER));
    }

    @Test
    void theRightPasswordDeletesTheAccount() {
        assertEquals(Result.DELETED, service.delete(user, "right").result());
        verify(deletion).deleteOwn(user);
    }

    @Test
    void aWrongOrMissingPasswordDeletesNothing() {
        assertEquals(Result.WRONG_PASSWORD, service.delete(user, "wrong").result());
        assertEquals(Result.WRONG_PASSWORD, service.delete(user, null).result());
        verify(deletion, never()).deleteOwn(any());
    }

    @Test
    void guessingIsStoppedEvenWithTheRightPassword() {
        for (int i = 0; i < LoginAttempts.MAX_FAILURES; i++) service.delete(user, "wrong");
        AccountDeletionService.Outcome outcome = service.delete(user, "right");
        assertEquals(Result.TOO_MANY_ATTEMPTS, outcome.result());
        assertTrue(outcome.retryAfter() > 0);
        verify(deletion, never()).deleteOwn(any());
    }

    @Test
    void anAdminCanNotDeleteTheirOwnAccount() {
        user.setRoles(Set.of(Role.ADMIN, Role.USER));
        assertEquals(Result.ADMIN_ACCOUNT, service.delete(user, "right").result());
        verify(deletion, never()).deleteOwn(any());
    }
}