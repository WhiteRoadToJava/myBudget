package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.AttendanceRequest;
import com.mybudget.server.dto.project.WorkerRequest;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerJob;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// Checks the workers list and a day of attendance; throws IllegalArgumentException (400).
// The currency is checked by the service (CurrencyCatalog).
public final class WorkerRules {
    public static final int MAX_WORKERS = 200;
    public static final int MAX_JOBS = 100;
    public static final int MAX_ATTENDANCE = 20_000;
    public static final int DEFAULT_WORK_DAYS = 26;
    public static final List<String> PAY_TYPES = List.of("MONTHLY", "DAILY", "FIXED");
    public static final List<String> STATUSES = List.of("PRESENT", "ABSENT", "LEAVE");
    private static final int NAME_MAX = 100;
    private static final int PHONE_MAX = 30;
    private static final int NOTES_MAX = 500;
    private static final int JOB_MAX = 200;

    // the app's day (as the statements and the schedules): the server runs in UTC, so
    // LocalDate.now() would refuse "today" for a user east of UTC after midnight
    public static final ZoneId ZONE = ZoneId.of("Asia/Damascus");

    private WorkerRules() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static List<ProjectWorker> workers(List<WorkerRequest> requested) {
        List<WorkerRequest> list = requested == null ? List.of() : requested;
        if (list.size() > MAX_WORKERS) throw new IllegalArgumentException("At most " + MAX_WORKERS + " workers");
        List<ProjectWorker> workers = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (WorkerRequest w : list) {
            String id = idOf(w.getId());
            if (!ids.add(id)) throw new IllegalArgumentException("The same worker twice");
            String payType = payType(w.getPayType());
            String currency = w.getCurrency() == null || w.getCurrency().isBlank() ? null : w.getCurrency().trim();
            if (currency == null) throw new IllegalArgumentException("A worker needs a currency");
            if (w.getStartDate() != null && w.getEndDate() != null && w.getEndDate().isBefore(w.getStartDate())) {
                throw new IllegalArgumentException("The end date is before the start date");
            }
            Double rate = null;
            Integer workDays = null;
            if (!"FIXED".equals(payType)) {
                rate = positive(w.getRate(), "MONTHLY".equals(payType) ? "salary" : "daily pay");
            }
            if ("MONTHLY".equals(payType)) {
                if (w.getStartDate() == null) throw new IllegalArgumentException("A monthly worker needs a start date");
                workDays = w.getWorkDaysPerMonth() == null ? DEFAULT_WORK_DAYS : w.getWorkDaysPerMonth();
                if (workDays < 1 || workDays > 31) throw new IllegalArgumentException("Working days in a month: 1 to 31");
            }
            ProjectWorker worker = new ProjectWorker(id, required(w.getName(), NAME_MAX, "worker's name"),
                    optional(w.getPhone(), PHONE_MAX, "phone"), payType, currency, rate, workDays,
                    w.getStartDate(), w.getEndDate(), optional(w.getNotes(), NOTES_MAX, "notes"),
                    "FIXED".equals(payType) ? jobs(w.getJobs()) : new ArrayList<>());
            workers.add(worker);
        }
        NameRules.requireUnique(workers.stream().map(ProjectWorker::getName).toList());
        return workers;
    }

    static List<WorkerJob> jobs(List<WorkerRequest.JobRequest> requested) {
        List<WorkerRequest.JobRequest> list = requested == null ? List.of() : requested;
        if (list.size() > MAX_JOBS) throw new IllegalArgumentException("At most " + MAX_JOBS + " jobs");
        List<WorkerJob> jobs = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (WorkerRequest.JobRequest j : list) {
            String id = idOf(j.getId());
            if (!ids.add(id)) throw new IllegalArgumentException("The same job twice");
            jobs.add(new WorkerJob(id, required(j.getDescription(), JOB_MAX, "job"),
                    positive(j.getAmount(), "job's amount"), j.getDoneDate()));
        }
        return jobs;
    }

    // a checked day: the status, and whether it counts toward the wage
    public record Day(String status, boolean paid) {
    }

    public static Day day(AttendanceRequest request, ProjectWorker worker, LocalDate today) {
        if (request.getDate() == null) throw new IllegalArgumentException("Choose the day");
        if (request.getDate().isAfter(today)) throw new IllegalArgumentException("The day is in the future");
        if (worker.getStartDate() != null && request.getDate().isBefore(worker.getStartDate())) {
            throw new IllegalArgumentException("The day is before the worker started");
        }
        if (worker.getEndDate() != null && request.getDate().isAfter(worker.getEndDate())) {
            throw new IllegalArgumentException("The day is after the worker left");
        }
        String status = request.getStatus() == null ? "" : request.getStatus().trim().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(status)) throw new IllegalArgumentException("Present, absent or leave");
        boolean paid = request.getPaid() != null ? request.getPaid() : "PRESENT".equals(status);
        return new Day(status, paid);
    }

    static String payType(String value) {
        String v = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!PAY_TYPES.contains(v)) throw new IllegalArgumentException("Monthly, daily or fixed");
        return v;
    }

    private static double positive(Double value, String what) {
        if (value == null || value.isNaN() || value.isInfinite() || value <= 0) {
            throw new IllegalArgumentException("The " + what + " must be above zero");
        }
        return Math.round(value * 100.0) / 100.0;
    }

    private static String idOf(String id) {
        return id == null || id.isBlank() ? UUID.randomUUID().toString() : id.trim();
    }

    private static String required(String value, int max, String what) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) throw new IllegalArgumentException("The " + what + " is empty");
        if (v.length() > max) throw new IllegalArgumentException("The " + what + " is too long");
        return v;
    }

    private static String optional(String value, int max, String what) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        if (v.length() > max) throw new IllegalArgumentException("The " + what + " is too long");
        return v;
    }
}