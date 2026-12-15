package com.mybudget.server.controllers;

import com.mybudget.server.modules.TrustedDevice;
import com.mybudget.server.modules.User;
import com.mybudget.server.services.auth.RefreshTokenService;
import com.mybudget.server.services.auth.TrustedDeviceService;
import com.mybudget.server.util.AuthCookies;
import com.mybudget.server.util.UserUtils;
import com.mybudget.server.filter.RelateLimitFilter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

// "My devices": the browsers the user trusted, and signing them out.
// Under /api/auth so the browser sends the device cookie (to mark "this device");
// the access token is still needed (the JWT filter checks it on these paths).
@RestController
@RequestMapping("/api/auth/devices")
@RequiredArgsConstructor
public class DeviceController {
    private final TrustedDeviceService trustedDeviceService;
    private final RefreshTokenService refreshTokenService;
    private final UserUtils userUtils;

    public record DeviceView(String id, String name, Instant createdAt, Instant lastUsedAt, boolean current) {
    }

    @GetMapping
    public List<DeviceView> list(@CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
                                 HttpServletRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        String current = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, RelateLimitFilter.clientIp(request));
        return trustedDeviceService.list(user.getUsername()).stream()
                .map(d -> view(d, d.getId().equals(current)))
                .toList();
    }

    // signs one other device out; this device signs out with the normal logout
    @DeleteMapping("/{id}")
    public ResponseEntity<?> signOut(@PathVariable String id,
                                     @CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
                                     HttpServletRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        String current = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, RelateLimitFilter.clientIp(request));
        if (id.equals(current)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("code", "THIS_DEVICE"));
        }
        if (!trustedDeviceService.forget(user.getUsername(), id)) {
            return ResponseEntity.notFound().build();
        }
        refreshTokenService.revokeDevice(user.getUsername(), id);
        return ResponseEntity.noContent().build();
    }

    // every device but this one: their logins end and they need a code again
    @PostMapping("/sign-out-others")
    public ResponseEntity<?> signOutOthers(@CookieValue(name = AuthCookies.DEVICE, required = false) String deviceCookie,
                                           @CookieValue(name = AuthCookies.REFRESH, required = false) String refreshCookie,
                                           HttpServletRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        String current = trustedDeviceService.findTrusted(user.getUsername(), deviceCookie, RelateLimitFilter.clientIp(request));
        trustedDeviceService.forgetAllExcept(user.getUsername(), current);
        refreshTokenService.revokeAllExcept(user.getUsername(), refreshTokenService.familyOf(refreshCookie));
        return ResponseEntity.noContent().build();
    }

    private static DeviceView view(TrustedDevice device, boolean current) {
        return new DeviceView(device.getId(), device.getName(), device.getCreatedAt(), device.getLastUsedAt(), current);
    }
}