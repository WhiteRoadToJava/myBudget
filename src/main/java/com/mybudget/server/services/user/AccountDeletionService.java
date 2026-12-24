package com.mybudget.server.services.user;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.Role;
import com.mybudget.server.services.admin.UserDeletionService;
import com.mybudget.server.util.LoginAttempts;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// "Delete my account" in the settings (Google Play asks for it): the user types the password,
// then the account and everything in it is deleted at once, as when an admin deletes it.
@Service
@RequiredArgsConstructor
public class AccountDeletionService {

    public enum Result { DELETED, WRONG_PASSWORD, TOO_MANY_ATTEMPTS, ADMIN_ACCOUNT }

    // retryAfter: seconds to wait, only for TOO_MANY_ATTEMPTS
    public record Outcome(Result result, long retryAfter) {
    }

    private final PasswordEncoder passwordEncoder;
    private final UserDeletionService userDeletionService;

    // an open, signed-in phone must not let someone guess the password here
    private final LoginAttempts attempts = new LoginAttempts();

    public Outcome delete(User user, String password) {
        // an admin is removed by another admin, so the last one always stays
        if (user.getRoles() != null && user.getRoles().contains(Role.ADMIN)) {
            return new Outcome(Result.ADMIN_ACCOUNT, 0);
        }
        long now = System.currentTimeMillis();
        long wait = attempts.retryAfter(user.getUsername(), now);
        if (wait > 0) {
            return new Outcome(Result.TOO_MANY_ATTEMPTS, wait);
        }
        if (password == null || !passwordEncoder.matches(password, user.getPassword())) {
            attempts.failed(user.getUsername(), now);
            return new Outcome(Result.WRONG_PASSWORD, 0);
        }
        attempts.succeeded(user.getUsername());
        userDeletionService.deleteOwn(user);
        return new Outcome(Result.DELETED, 0);
    }
}