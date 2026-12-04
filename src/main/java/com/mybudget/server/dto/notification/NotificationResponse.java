package com.mybudget.server.dto.notification;

import java.time.Instant;
import java.util.Map;

public record NotificationResponse(String id, String type, Map<String, String> params, String link,
                                   boolean read, Instant createdAt) {
}