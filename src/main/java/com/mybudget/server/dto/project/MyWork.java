package com.mybudget.server.dto.project;

import com.mybudget.server.modules.project.WorkerJob;

import java.time.LocalDate;
import java.util.List;

// One project where the signed-in user is a worker (phase 5B, read only): his own terms, wage,
// payments and balance. Nothing of the owner's accounts, the project's money or other workers.
public record MyWork(
        String projectId,
        String projectName,
        String ownerName,
        boolean projectClosed,
        Worker worker,
        WorkerBalance balance,
        List<Payment> payments,
        // the owner's messages he has not read yet
        long unreadMessages
) {
    public record Worker(String id, String name, String payType, String currency, Double rate,
                         Integer workDaysPerMonth, LocalDate startDate, LocalDate endDate, List<WorkerJob> jobs) {
    }

    // a payment to him: the day, the money he got and what it settled of his wage
    public record Payment(String id, LocalDate date, double amount, String currency, double settled, String settledCurrency) {    }
}