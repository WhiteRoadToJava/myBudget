package com.mybudget.server.services.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

// Asks Cloudflare whether the Turnstile token from the page is real (a person, not a script).
// Without TURNSTILE_SECRET (local dev) every token passes.
@Slf4j
@Service
public class TurnstileVerifier {

    private static final String VERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private final String secret;
    private final RestClient client;

    public TurnstileVerifier(@Value("${app.turnstile.secret:}") String secret) {
        this.secret = secret == null ? "" : secret.trim();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().requestFactory(factory).build();
        if (this.secret.isEmpty()) {
            log.warn("TURNSTILE_SECRET is not set: the CAPTCHA is not checked");
        }
    }

    public boolean isEnabled() {
        return !secret.isEmpty();
    }

    public boolean verify(String token) {
        if (!isEnabled()) return true;
        if (token == null || token.isBlank() || token.length() > 2048) return false;

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secret);
        form.add("response", token);
        try {
            Map<?, ?> answer = client.post()
                    .uri(VERIFY_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            boolean ok = answer != null && Boolean.TRUE.equals(answer.get("success"));
            if (!ok) log.info("Turnstile refused a token: {}", answer == null ? null : answer.get("error-codes"));
            return ok;
        } catch (Exception e) {
            // Cloudflare cannot be reached: let the user in rather than lock everyone out
            log.error("Turnstile check failed, letting the request through: {}", e.getMessage());
            return true;
        }
    }
}