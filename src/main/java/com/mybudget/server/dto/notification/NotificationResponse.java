package com.mybudget.server.dto.notification;

import java.time.LocalDateTime;
import java.util.Map;

public record NotificationResponse(String id, String type, Map<String, String> params, String link,
                                   boolean read, LocalDateTime createdAt) {
}