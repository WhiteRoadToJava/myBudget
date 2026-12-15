package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.WorkerBalance;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerJob;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// What a worker earned (due) and got (paid), without the database, so it can be tested alone.
// - DAILY: paid days x rate.
// - MONTHLY: each month that has ended (or the month he left, once that day passed):
//   a full month = salary - days not paid x (salary / working days), never below 0;
//   a month he started or left inside = salary / working days x paid days (at most the salary).
//   The running month is shown as "so far" and is not due yet.
// - FIXED: the jobs marked done.
public final class WorkerWages {

    // one day of attendance
    public record Day(String workerId, LocalDate date, boolean paid) {
    }

    // a payment to a worker: what it settles in his currency
    public record Payment(String workerId, String currency, double amount, boolean cancelled) {
    }

    private WorkerWages() {
    }

    public static List<WorkerBalance> of(List<ProjectWorker> workers, List<Day> days, List<Payment> payments, LocalDate today) {
        if (workers == null) return List.of();
        Map<String, List<Day>> daysOf = days.stream().collect(Collectors.groupingBy(Day::workerId));
        return workers.stream()
                .map(w -> of(w, daysOf.getOrDefault(w.getId(), List.of()), payments, today))
                .toList();
    }

    public static WorkerBalance of(ProjectWorker worker, List<Day> days, List<Payment> payments, LocalDate today) {
        int paidDays = (int) days.stream().filter(Day::paid).count();
        double due;
        Double soFar = null;
        List<WorkerBalance.WorkerMonth> months = new ArrayList<>();
        switch (worker.getPayType()) {
            case "DAILY" -> due = paidDays * rate(worker);
            case "FIXED" -> due = worker.getJobs() == null ? 0 : worker.getJobs().stream()
                    .filter(j -> j.getDoneDate() != null && !j.getDoneDate().isAfter(today))
                    .mapToDouble(WorkerJob::getAmount).sum();
            default -> {
                due = 0;
                LocalDate start = worker.getStartDate();
                if (start != null && !start.isAfter(today)) {
                    YearMonth month = YearMonth.from(start);
                    YearMonth last = YearMonth.from(worker.getEndDate() != null && worker.getEndDate().isBefore(today)
                            ? worker.getEndDate() : today);
                    while (!month.isAfter(last)) {
                        WorkerBalance.WorkerMonth wage = month(worker, month, days);
                        LocalDate periodEnd = worker.getEndDate() != null && worker.getEndDate().isBefore(month.atEndOfMonth())
                                ? worker.getEndDate() : month.atEndOfMonth();
                        if (periodEnd.isBefore(today)) {
                            months.add(wage);
                            due += wage.wage();
                        } else {
                            soFar = wage.wage();
                        }
                        month = month.plusMonths(1);
                    }
                }
            }
        }
        double paid = payments.stream()
                .filter(p -> p.workerId().equals(worker.getId()) && !p.cancelled()
                        && (p.currency() == null || p.currency().equalsIgnoreCase(worker.getCurrency())))
                .mapToDouble(Payment::amount).sum();
        due = round(due);
        paid = round(paid);
        months.sort(Comparator.comparing(WorkerBalance.WorkerMonth::month).reversed());
        return new WorkerBalance(worker.getId(), worker.getCurrency(), due, paid, round(due - paid),
                soFar == null ? null : round(soFar), months, paidDays);
    }

    // one month of a MONTHLY worker (also the running one, "so far")
    static WorkerBalance.WorkerMonth month(ProjectWorker worker, YearMonth month, List<Day> days) {
        double salary = rate(worker);
        int workDays = worker.getWorkDaysPerMonth() == null ? WorkerRules.DEFAULT_WORK_DAYS : worker.getWorkDaysPerMonth();
        double dayPay = salary / workDays;
        LocalDate first = month.atDay(1);
        LocalDate last = month.atEndOfMonth();
        boolean full = !worker.getStartDate().isAfter(first)
                && (worker.getEndDate() == null || !worker.getEndDate().isBefore(last));
        List<Day> inMonth = days.stream().filter(d -> YearMonth.from(d.date()).equals(month)).toList();
        int paidDays = (int) inMonth.stream().filter(Day::paid).count();
        List<String> deducted = inMonth.stream().filter(d -> !d.paid()).map(d -> d.date().toString()).sorted().toList();
        double wage = full
                ? Math.max(0, salary - deducted.size() * dayPay)
                : Math.min(salary, paidDays * dayPay);
        return new WorkerBalance.WorkerMonth(month.toString(), round(wage), full, paidDays, full ? deducted : List.of());
    }

    private static double rate(ProjectWorker worker) {
        return worker.getRate() == null ? 0 : worker.getRate();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}