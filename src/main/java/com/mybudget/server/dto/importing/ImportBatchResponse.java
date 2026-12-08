package com.mybudget.server.dto.importing;

import com.mybudget.server.modules.ImportBatch;

import java.time.LocalDateTime;

public record ImportBatchResponse(
        String id,
        String fileName,
        LocalDateTime createdAt,
        int incomes,
        int expenses,
        LocalDateTime undoneAt
) {
    public static ImportBatchResponse of(ImportBatch batch) {
        return new ImportBatchResponse(batch.getId(), batch.getFileName(), batch.getCreatedAt(),
                batch.getIncomes(), batch.getExpenses(), batch.getUndoneAt());
    }
}
