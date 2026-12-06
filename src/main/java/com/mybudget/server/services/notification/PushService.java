package com.mybudget.server.services.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybudget.server.dto.push.PushSubscribeRequest;
import com.mybudget.server.modules.Notification;
import com.mybudget.server.modules.PushSubscription;
import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.PushSubscriptionRepository;
import com.mybudget.server.util.push.WebPushCrypto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

// Notifications on the phone (Web Push, PWA phase 4): each new notification is also sent to
// the user's devices that turned it on. Off when the VAPID keys are not set (VAPID_PUBLIC_KEY,
// VAPID_PRIVATE_KEY on the server; never in git). Sending never stops the work that made it.
@Slf4j
@Service
@RequiredArgsConstructor
public class PushService {
    private final PushSubscriptionRepository repository;
    private final ObjectMapper objectMapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${app.push.public-key:}")
    private String publicKey;
    @Value("${app.push.private-key:}")
    private String privateKey;
    @Value("${app.push.subject:mailto:support@mybudget.win}")
    private String subject;

    public boolean enabled() {
        return publicKey != null && !publicKey.isBlank() && privateKey != null && !privateKey.isBlank();
    }

    public String publicKey() {
        return enabled() ? publicKey : "";
    }

    // this device gets this user's notifications (another user's device becomes this user's)
    public void subscribe(User user, PushSubscribeRequest request) {
        PushSubscription s = repository.findByEndpoint(request.endpoint()).orElseGet(PushSubscription::new);
        s.setUserId(user.getId());
        s.setEndpoint(request.endpoint());
        s.setP256dh(request.keys().p256dh());
        s.setAuth(request.keys().auth());
        s.setCreatedAt(Instant.now());
        repository.save(s);
    }

    public void unsubscribe(User user, String endpoint) {
        repository.deleteByEndpointAndUserId(endpoint, user.getId());
    }

    // sends in the background to every device of the user
    public void send(User user, Notification n) {
        if (!enabled() || user == null || user.getId() == null) return;
        String language = user.getPreferences() == null ? null : user.getPreferences().getLanguage();
        NotificationTexts.Text text = NotificationTexts.render(n.getType(), n.getParams(), language);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", text.title());
        payload.put("body", text.body());
        payload.put("link", n.getLink());
        payload.put("lang", NotificationTexts.languageOf(language));
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsString(payload).getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            return;
        }
        for (PushSubscription s : repository.findByUserId(user.getId())) {
            sendTo(s, bytes);
        }
    }

    private void sendTo(PushSubscription s, byte[] payload) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(s.getEndpoint()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Encoding", "aes128gcm")
                    .header("Content-Type", "application/octet-stream")
                    .header("TTL", "86400")
                    .header("Urgency", "normal")
                    .header("Authorization", WebPushCrypto.vapidHeader(s.getEndpoint(), subject, publicKey, privateKey,
                            Instant.now().getEpochSecond()))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(WebPushCrypto.encrypt(payload, s.getP256dh(), s.getAuth())))
                    .build();
            http.sendAsync(request, HttpResponse.BodyHandlers.discarding()).thenAccept(response -> {
                // the device turned it off or the browser was removed: forget it
                if (response.statusCode() == 404 || response.statusCode() == 410) {
                    repository.delete(s);
                } else if (response.statusCode() >= 400) {
                    log.warn("Push to a device of user {} answered {}", s.getUserId(), response.statusCode());
                }
            }).exceptionally(e -> {
                log.warn("Push to a device of user {} failed: {}", s.getUserId(), e.getMessage());
                return null;
            });
        } catch (Exception e) {
            log.warn("Push to a device of user {} not sent: {}", s.getUserId(), e.getMessage());
        }
    }
}
