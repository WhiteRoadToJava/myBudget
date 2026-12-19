package com.mybudget.server.dto.project;

import java.time.Instant;
import java.time.LocalDate;

public record MessageResponse(
        String id,
        boolean fromWorker,
        String text,
        String kind,
        String aboutType,
        LocalDate aboutDate,
        String aboutPaymentId,
        String status,
        Instant createdAt,
        boolean read
) {
}