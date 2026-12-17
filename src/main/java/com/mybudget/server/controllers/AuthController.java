
package com.mybudget.server.controllers;


import com.mybudget.server.dto.auth.*;
import com.mybudget.server.dto.RegisterRequest;
import com.mybudget.server.dto.RegisterResponse;
import com.mybudget.server.dto.auth.password.ResetPasswordRequest;
import com.mybudget.server.filter.RelateLimitFilter;
import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.enums.Role;
import com.mybudget.server.modules.User;
import com.mybudget.server.services.AccountVerificationService;
import com.mybudget.server.services.AuthService;
import com.mybudget.server.services.auth.TrustedDeviceService;
import com.mybudget.server.services.notification.NotificationService;
import com.mybudget.server.services.subscription.SubscriptionService;
import com.mybudget.server.services.UserService;


import com.mybudget.server.services.auth.PasswordResetService;
import com.mybudget.server.util.LoginAttempts;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import com.mybudget.server.services.auth.RefreshTokenService;
import com.mybudget.server.util.AuthCookies;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import com.mybudget.server.services.auth.TurnstileVerifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mybudget.server.util.JwtUtil;


import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserService userService;
    private final AuthService authService;
    private final AccountVerificationService accountVerificationService;
    private final SubscriptionService subscriptionService;
    private final PasswordResetService passwordResetService;
    private final LoginAttempts loginAttempts = new LoginAttempts();
    private final TurnstileVerifier turnstileVerifier;
    private final NotificationService notificationService;
    private final RefreshTokenService refreshTokenService;
    private final TrustedDeviceService trustedDeviceService;

    // false only on a local http:// setup; production is https
    @Value("${app.auth.cookie-secure:true}")
    private boolean secureCookies;

    // /refresh needs this header: a form or a link from another site can't send it,
    // and another site's script can't either (CORS allows only our frontend)
    public static final String CSRF_HEADER = "X-Requested-With";
    public static final String CSRF_VALUE = "MyBudget";

    @PostMapping("register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest registerRequest) {
        // a person, not a script, before any email is sent
        if (!turnstileVerifier.verify(registerRequest.getCaptchaToken())) {
            return ResponseEntity.badRequest().body(Map.of("code", "CAPTCHA_FAILED"));
        }
        // check if username already exists
        if (userService.existsByUsername(registerRequest.getUsername())) {
            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body("Username already exists.");
        }

        // map the AuthRequest to a User entity
        User user = mapRegisterRequestToUser(registerRequest);
        user.setRoles(Set.of(Role.USER));
        user.setEnabled(false);
        subscriptionService.startTrial(user);
        authService.registerUser(user);

        accountVerificationService.sendActivationEmail(user, registerRequest.getLanguage());

        // create respons object
        RegisterResponse response = new RegisterResponse(
                "User registered successfully",
                user.getUsername(),
                user.getRoles()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PostMapping("/activate")
    public ResponseEntity<?> activate(@Valid @RequestBody ActivationRequest request) {
        accountVerificationService.activate(request.getToken());
        return ResponseEntity.ok(Map.of("Message", "Account activated"));
    }


    @PostMapping("/resend-activation")
    public ResponseEntity<?> resendActivation(@Valid @RequestBody EmailRequest request) {
        accountVerificationService.resendActivation(request.getUsername(), request.getLanguage());

        return ResponseEntity.ok(
                Map.of(
                        "Message",
                        "If the account exists and is not activated, mew email has been sent"
                ));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest authRequest, HttpServletRequest request,
                                   @CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
                                   @CookieValue(name = AuthCookies.REFRESH, required = false) String refreshCookie) {
        long locked = loginAttempts.retryAfter(authRequest.getUsername(), System.currentTimeMillis());
        if (locked > 0) {
            return ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, String.valueOf(locked))
                    .body(Map.of("code", "TOO_MANY_ATTEMPTS", "retryAfter", locked));
        }

        // after wrong passwords, the page must show the CAPTCHA and send its token
        if (loginAttempts.needsCaptcha(authRequest.getUsername(), System.currentTimeMillis())
                && !turnstileVerifier.verify(authRequest.getCaptchaToken())) {
            return ResponseEntity.badRequest().body(Map.of("code", "CAPTCHA_REQUIRED"));
        }
        try {
            // authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            authRequest.getUsername(),
                            authRequest.getPassword()
                    )
            );
            loginAttempts.succeeded(authRequest.getUsername());

            // set authentication in the security context
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // get UserDetails
            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            User user = userService.findByUsername(userDetails.getUsername());
            String ip = RelateLimitFilter.clientIp(request);
            String userAgent = request.getHeader(HttpHeaders.USER_AGENT);

            // a browser the user never approved: the right password is not enough, a code
            // goes to the email. A browser that already has this user's refresh cookie was
            // signed in before this check existed: it is trusted without a code.
            // With the check off, the browser is trusted at once (so it is in "my devices").
            // The account's very first device (it never trusted one) needs no code either.
            String deviceId = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, ip);
            if (needsDeviceApproval(user) && !refreshTokenService.belongsTo(refreshCookie, user.getUsername())
                    && !com.mybudget.server.services.auth.DeviceRules.isFirstDevice(
                    user.getFirstDeviceTrustedAt(), trustedDeviceService.count(user.getUsername()))) {
                return signedIn(user, userAgent, deviceId, null);
            }
            if (needsDeviceApproval(user) && !refreshTokenService.belongsTo(refreshCookie, user.getUsername())) {
                String challengeId = trustedDeviceService.startChallenge(user, userAgent, ip, authRequest.getLanguage());
                return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                        "code", "DEVICE_APPROVAL_REQUIRED",
                        "challengeId", challengeId,
                        "email", com.mybudget.server.services.auth.DeviceRules.maskEmail(user.getUsername())));
            }
            TrustedDeviceService.Trusted trusted = trustedDeviceService.trust(user.getUsername(), userAgent, ip);
            return signedIn(user, userAgent, trusted.id(), trusted.raw());

            // return response with cookie-header and body
        } catch (DisabledException e) {
            // Spring checks "enabled" BEFORE the password. Only reveal that the account is not
            // activated when the password is correct, otherwise anyone could probe emails.
            if (authService.passwordMatches(authRequest.getUsername(), authRequest.getPassword())) {
                // turned off by the admin: activating or resetting the password will not help
                if (Boolean.TRUE.equals(userService.findByUsername(authRequest.getUsername()).getDisabledByAdmin())) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "ACCOUNT_DISABLED"));
                }
                return ResponseEntity
                        .status(HttpStatus.FORBIDDEN)
                        .body(Map.of(
                                "code", "ACCOUNT_NOT_ACTIVATED",
                                "message", "Account is not activated. Check your email."));
            }
            loginAttempts.failed(authRequest.getUsername(), System.currentTimeMillis());
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Incorrect username or password");
        } catch (AuthenticationException e) {
            loginAttempts.failed(authRequest.getUsername(), System.currentTimeMillis());
            tellIfLocked(authRequest.getUsername());
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Incorrect username or password");
        }
    }


    // A new access token (and a new refresh token) from the refresh cookie, without the
    // password. Each refresh token works once; an old one used again ends that login.
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(
            @CookieValue(name = AuthCookies.REFRESH, required = false) String refreshCookie,
            @RequestHeader(name = CSRF_HEADER, required = false) String csrf,
            @CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
            HttpServletRequest request) {
        if (!CSRF_VALUE.equals(csrf)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "CSRF_HEADER_MISSING"));
        }
        try {
            RefreshTokenService.Rotation rotation = refreshTokenService.rotate(
                    refreshCookie, request.getHeader(HttpHeaders.USER_AGENT), this::passwordChangedAt);
            User user = userService.findByUsername(rotation.username());
            if (Boolean.FALSE.equals(user.getEnabled())) {
                refreshTokenService.revokeAll(user.getUsername());
                return signedOut("ACCOUNT_DISABLED");
            }
            String jwt = jwtUtil.generateToken(new org.springframework.security.core.userdetails.User(
                    user.getUsername(), "", java.util.List.of()));
            ResponseEntity.BodyBuilder answer = ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, AuthCookies.refresh(rotation.raw(), refreshTokenService.lifetime(), secureCookies).toString());
            // signed in before trusted devices existed: this browser is trusted now, without a code,
            // and the login is tied to it (signing the device out ends the login)
            String ip = RelateLimitFilter.clientIp(request);
            String deviceId = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, ip);
            if (deviceId == null) {
                TrustedDeviceService.Trusted trusted = trustedDeviceService.trust(user.getUsername(), request.getHeader(HttpHeaders.USER_AGENT), ip);
                deviceId = trusted.id();
                answer.header(HttpHeaders.SET_COOKIE,
                        AuthCookies.device(trusted.raw(), TrustedDeviceService.DEVICE_LIFETIME, secureCookies).toString());
            }
            if (!deviceId.equals(rotation.deviceId())) {
                refreshTokenService.attachDevice(rotation.raw(), deviceId);
            }
            return answer.body(new AuthResponse(jwt, user.getUsername(), user.getRoles()));
        } catch (RefreshTokenService.InvalidRefreshTokenException e) {
            // a second tab refreshed at the same moment: its cookie is already the new one, keep it
            if (e.getReason() == com.mybudget.server.services.auth.RefreshTokenRules.Check.JUST_REPLACED) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code", "REFRESH_RACE"));
            }
            return signedOut("REFRESH_INVALID");
        } catch (org.springframework.security.core.userdetails.UsernameNotFoundException e) {
            return signedOut("REFRESH_INVALID");
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(@CookieValue(name = AuthCookies.REFRESH, required = false) String refreshCookie) {
        // this login can't get new access tokens any more; the cookies are cleared
        refreshTokenService.revoke(refreshCookie);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, AuthCookies.clearRefresh(secureCookies).toString())
                .header(HttpHeaders.SET_COOKIE, AuthCookies.clearOldJwt(secureCookies).toString())
                .body("Logout successful");
    }

    // The 6-digit code from the email: the sign-in goes on, and this browser is trusted.
    @PostMapping("/verify-device")
    public ResponseEntity<?> verifyDevice(@Valid @RequestBody DeviceCodeRequest body, HttpServletRequest request) {
        try {
            String username = trustedDeviceService.verify(body.getChallengeId(), body.getCode());
            User user = userService.findByUsername(username);
            if (Boolean.FALSE.equals(user.getEnabled())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("code", "ACCOUNT_DISABLED"));
            }
            String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
            TrustedDeviceService.Trusted trusted = trustedDeviceService.trust(username, userAgent, RelateLimitFilter.clientIp(request));
            return signedIn(user, userAgent, trusted.id(), trusted.raw());
        } catch (TrustedDeviceService.DeviceCodeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("code", "DEVICE_CODE_" + e.getReason().name()));
        }
    }

    // a new code for the same sign-in (at most once a minute)
    @PostMapping("/resend-device-code")
    public ResponseEntity<?> resendDeviceCode(@RequestBody DeviceCodeRequest body) {
        try {
            boolean sent = trustedDeviceService.resend(body.getChallengeId(), userService::findByUsername);
            return sent
                    ? ResponseEntity.ok(Map.of("code", "DEVICE_CODE_SENT"))
                    : ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("code", "DEVICE_CODE_TOO_SOON"));
        } catch (TrustedDeviceService.DeviceCodeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("code", "DEVICE_CODE_" + e.getReason().name()));
        }
    }

    // on unless the user turned it off in the settings
    private static boolean needsDeviceApproval(User user) {
        return user.getPreferences() == null || !Boolean.FALSE.equals(user.getPreferences().getNewDeviceApproval());
    }

    // the answer of a finished sign-in: a short access token in the body (kept in the page's
    // memory, sent as Bearer), a long refresh token in an HttpOnly cookie to get the next ones
    // (tied to the device), and the device cookie when this browser was just trusted
    private ResponseEntity<?> signedIn(User user, String userAgent, String deviceId, String newDevice) {
        String jwt = jwtUtil.generateToken(new org.springframework.security.core.userdetails.User(
                user.getUsername(), "", java.util.List.of()));
        String refresh = refreshTokenService.issue(user.getUsername(), userAgent, deviceId);
        ResponseEntity.BodyBuilder answer = ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, AuthCookies.refresh(refresh, refreshTokenService.lifetime(), secureCookies).toString())
                .header(HttpHeaders.SET_COOKIE, AuthCookies.clearOldJwt(secureCookies).toString());
        if (newDevice != null) {
            answer.header(HttpHeaders.SET_COOKIE,
                    AuthCookies.device(newDevice, TrustedDeviceService.DEVICE_LIFETIME, secureCookies).toString());
        }
        return answer.body(new AuthResponse(jwt, user.getUsername(), user.getRoles()));
    }

    private ResponseEntity<?> signedOut(String code) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.SET_COOKIE, AuthCookies.clearRefresh(secureCookies).toString())
                .body(Map.of("code", code));
    }

    private java.time.Instant passwordChangedAt(String username) {
        return userService.existsByUsername(username)
                ? userService.findByUsername(username).getPasswordCreatedAt()
                : null;
    }

    // kolla om en user är authenticated
    @GetMapping("/check")
    public ResponseEntity<?> checkAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // kontrollera om användaren är authenticated
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return ResponseEntity.ok().body(null);
        }

        // returnera user info om authentication
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        User user = userService.findByUsername(userDetails.getUsername());

        // added getter for everything i can to return in the respond to the client
        // also had to add them to login since we use the same DTO..
        // a better solution would be to create two separate DTOs
        return ResponseEntity.ok(new AuthResponse(
                "Authenticated",
                user.getUsername(),
                user.getRoles()
        ));
    }


    // The other devices are signed out (and must use a code again); this one stays signed in
    // with new tokens, because the tokens from before the change no longer work.
    @PostMapping("/update-password")
    public ResponseEntity<?> updatePassord(@Valid @RequestBody PasswordRequest requset,
                                           @CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
                                           HttpServletRequest request) {
        User user = authService.updatePassword(requset);
        String ip = RelateLimitFilter.clientIp(request);
        String deviceId = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, ip);
        refreshTokenService.revokeAllExcept(user.getUsername(), null);
        trustedDeviceService.forgetAllExcept(user.getUsername(), deviceId);
        return signedIn(user, request.getHeader(HttpHeaders.USER_AGENT), deviceId, null);
    }


    private User mapRegisterRequestToUser(RegisterRequest registerRequest) {
        return new User(
                registerRequest.getUsername(),
                registerRequest.getPassword(),
                registerRequest.getFirstName(),
                registerRequest.getLastName(),
                registerRequest.getPhone(),
                null // the end date is never taken from the request
        );
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody EmailRequest request) {
        passwordResetService.requestReset(request.getUsername(), request.getLanguage());
        return ResponseEntity.ok(Map.of("message",
                "If an account exists for this email, a reset link has been sent"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        String username = passwordResetService.resetPassword(request);
        // the owner proved the email: wrong passwords typed before no longer lock the login
        loginAttempts.succeeded(username);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }


    // the last wrong password locked the account: the owner sees it next time they log in
    private void tellIfLocked(String email) {
        long seconds = loginAttempts.retryAfter(email, System.currentTimeMillis());
        if (seconds <= 0 || !userService.existsByUsername(email)) return;
        String minutes = String.valueOf(Math.max(1, (seconds + 59) / 60));
        notificationService.notify(userService.findByUsername(email), NotificationType.ACCOUNT_LOCKED, null,
                Map.of("minutes", minutes), "/user/settings");
    }
}
