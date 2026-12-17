package com.mybudget.server.services.auth;

import com.mybudget.server.dto.auth.password.ResetPasswordRequest;
import com.mybudget.server.exeptions.InvalidTokenException;
import com.mybudget.server.exeptions.InvalidTokenException.Reason;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.VerificationToken;
import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.enums.TokenType;
import com.mybudget.server.repositories.UserRepository;
import com.mybudget.server.services.TokenService;
import com.mybudget.server.services.mail.EmailService;
import com.mybudget.server.services.mail.EmailTemplates;
import com.mybudget.server.services.notification.NotificationService;
import lombok.RequiredArgsConstructor;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;


@Service
@RequiredArgsConstructor
public class PasswordResetService {
    private static final Duration REST_TTL = Duration.ofHours(1);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private final TokenService tokenService;
    private final EmailService emailService;
    private final EmailTemplates emailTemplates;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final RefreshTokenService refreshTokenService;
    private final TrustedDeviceService trustedDeviceService;

    @Value("${app.frontend.path}")
    private String frontendUrl;


    public void requestReset(String username, String language) {
        userRepository.findByUsername(username)
                // an account the admin turned off gets no link (the answer stays the same)
                .filter(u -> !Boolean.TRUE.equals(u.getDisabledByAdmin()))
                .filter(u -> !tokenService.issuedWithin(u.getUsername(), TokenType.PASSWORD_RESET, RESEND_COOLDOWN))
                .ifPresent(u -> {
                    String token = tokenService.createToken(u.getUsername(), TokenType.PASSWORD_RESET, REST_TTL);
                    String link = frontendUrl.replaceAll("/+$", "") + "/auth/reset-password?token=" + token;
                    EmailTemplates.Mail mail = emailTemplates.passwordReset(language, u.getFirstName(), link);
                    emailService.send(u.getUsername(), mail.subject(), mail.html());
                });
    }


    // returns the account, so the login lock of that email can be lifted
    public String resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Password do not match");
        }

        VerificationToken token = tokenService.consume(request.getToken(), TokenType.PASSWORD_RESET);
        User user = userRepository.findByUsername(token.getUsername())
                .orElseThrow(() -> new InvalidTokenException(Reason.TOKEN_INVALID));

        // a link sent before the admin turned the account off does not turn it on again
        if (Boolean.TRUE.equals(user.getDisabledByAdmin())) throw new InvalidTokenException(Reason.TOKEN_INVALID);

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordCreatedAt(Instant.now());
        if (Boolean.FALSE.equals(user.getEnabled())) {
            user.setEnabled(true);
        }
        userRepository.save(user);
        // whoever knew the old password is signed out everywhere
        refreshTokenService.revokeAll(user.getUsername());
        // and every device needs the code again
        trustedDeviceService.forgetAllExcept(user.getUsername(), null);
        notificationService.notify(user, NotificationType.PASSWORD_CHANGED, null, null, "/user/settings");

        return user.getUsername();
    }
}


