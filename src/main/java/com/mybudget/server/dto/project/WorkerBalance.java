package com.mybudget.server.dto.project;

import java.util.List;

// What a worker earned and got, in his currency. balance = due - paid:
// above 0 owed to him, 0 settled, below 0 an advance.
// monthSoFar: a MONTHLY worker's running month, for information (not due before its end).
public record WorkerBalance(
        String workerId,
        String currency,
        double due,
        double paid,
        double balance,
        Double monthSoFar,
        List<WorkerMonth> months,
        int paidDays
) {
    // a MONTHLY worker's month: its wage, and the days not paid that were deducted
    public record WorkerMonth(String month, double wage, boolean full, int paidDays, List<String> deductedDays) {
    }
}