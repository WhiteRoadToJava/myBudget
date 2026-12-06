package com.mybudget.server.controllers;

import com.mybudget.server.dto.push.PushSubscribeRequest;
import com.mybudget.server.services.notification.PushService;
import com.mybudget.server.util.UserUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Notifications on the phone: the server's public key, and turning a device on or off
@RestController
@RequestMapping("/api/user/push")
@RequiredArgsConstructor
public class PushController {
    private final PushService pushService;
    private final UserUtils userUtils;

    // "" when push is not set up on the server: the app hides the button
    @GetMapping("/public-key")
    public ResponseEntity<Map<String, String>> publicKey() {
        return ResponseEntity.ok(Map.of("publicKey", pushService.publicKey()));
    }

    @PostMapping("/subscribe")
    public ResponseEntity<Void> subscribe(@Valid @RequestBody PushSubscribeRequest request) {
        pushService.subscribe(userUtils.getCurrentAuthenticatedUser(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@RequestBody Map<String, String> body) {
        String endpoint = body.get("endpoint");
        if (endpoint != null) pushService.unsubscribe(userUtils.getCurrentAuthenticatedUser(), endpoint);
        return ResponseEntity.noContent().build();
    }
}
