package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.AttendanceRequest;
import com.mybudget.server.dto.project.WorkerRequest;
import com.mybudget.server.modules.project.ProjectWorker;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkerRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    private static WorkerRequest request(String payType, Double rate, LocalDate start) {
        WorkerRequest w = new WorkerRequest();
        w.setName(" Ahmad ");
        w.setPayType(payType);
        w.setCurrency("USD");
        w.setRate(rate);
        w.setStartDate(start);
        return w;
    }

    @Test
    void aMonthlyWorkerNeedsASalaryAndAStartDate() {
        ProjectWorker w = WorkerRules.workers(List.of(request("monthly", 500.0, TODAY))).get(0);
        assertEquals("Ahmad", w.getName());
        assertEquals("MONTHLY", w.getPayType());
        assertEquals(Integer.valueOf(26), w.getWorkDaysPerMonth());
        assertThrows(IllegalArgumentException.class, () -> WorkerRules.workers(List.of(request("MONTHLY", 500.0, null))));
        assertThrows(IllegalArgumentException.class, () -> WorkerRules.workers(List.of(request("DAILY", 0.0, null))));
        assertThrows(IllegalArgumentException.class, () -> WorkerRules.workers(List.of(request("WEEKLY", 10.0, null))));
    }

    @Test
    void aFixedWorkerHasJobsAndNoRate() {
        WorkerRequest r = request("FIXED", 99.0, null);
        WorkerRequest.JobRequest job = new WorkerRequest.JobRequest();
        job.setDescription("Paint");
        job.setAmount(300.0);
        r.setJobs(List.of(job));
        ProjectWorker w = WorkerRules.workers(List.of(r)).get(0);
        assertEquals((Double) null, w.getRate());
        assertEquals(1, w.getJobs().size());
    }

    @Test
    void presentCountsTowardTheWageByDefault() {
        ProjectWorker w = new ProjectWorker("w1", "Ahmad", null, "DAILY", "USD", 20.0, null,
                LocalDate.of(2026, 12, 1), null, null, new ArrayList<>());
        AttendanceRequest present = new AttendanceRequest();
        present.setDate(TODAY);
        present.setStatus("present");
        assertTrue(WorkerRules.day(present, w, TODAY).paid());
        AttendanceRequest leave = new AttendanceRequest();
        leave.setDate(TODAY);
        leave.setStatus("LEAVE");
        assertFalse(WorkerRules.day(leave, w, TODAY).paid());
        leave.setPaid(true);
        assertTrue(WorkerRules.day(leave, w, TODAY).paid());
    }

    @Test
    void aDayInTheFutureOrBeforeHeStartedIsRefused() {
        ProjectWorker w = new ProjectWorker("w1", "Ahmad", null, "DAILY", "USD", 20.0, null,
                LocalDate.of(2026, 12, 10), null, null, new ArrayList<>());
        AttendanceRequest day = new AttendanceRequest();
        day.setStatus("PRESENT");
        day.setDate(TODAY.plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> WorkerRules.day(day, w, TODAY));
        day.setDate(LocalDate.of(2026, 12, 9));
        assertThrows(IllegalArgumentException.class, () -> WorkerRules.day(day, w, TODAY));
    }
}