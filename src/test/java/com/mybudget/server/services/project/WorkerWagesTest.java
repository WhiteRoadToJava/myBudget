package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.WorkerBalance;
import com.mybudget.server.modules.project.ProjectWorker;
import com.mybudget.server.modules.project.WorkerJob;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorkerWagesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    private static ProjectWorker worker(String payType, Double rate, LocalDate start, LocalDate end) {
        return new ProjectWorker("w1", "Ahmad", null, payType, "USD", rate, "MONTHLY".equals(payType) ? 25 : null,
                start, end, null, new ArrayList<>());
    }

    private static WorkerWages.Day day(String date, boolean paid) {
        return new WorkerWages.Day("w1", LocalDate.parse(date), paid);
    }

    @Test
    void aDailyWorkerEarnsHisPaidDays() {
        ProjectWorker w = worker("DAILY", 20.0, LocalDate.of(2026, 12, 1), null);
        List<WorkerWages.Day> days = List.of(day("2026-12-01", true), day("2026-12-02", true), day("2026-12-03", false));
        WorkerBalance b = WorkerWages.of(w, days, List.of(), TODAY);
        assertEquals(40, b.due());
        assertEquals(2, b.paidDays());
    }

    @Test
    void aFullMonthIsTheSalaryLessTheDaysNotPaid() {
        // salary 500, 25 working days: one day = 20
        ProjectWorker w = worker("MONTHLY", 500.0, LocalDate.of(2026, 10, 1), null);
        List<WorkerWages.Day> days = List.of(day("2026-11-04", false), day("2026-11-11", false), day("2026-11-12", true));
        WorkerBalance b = WorkerWages.of(w, days, List.of(), TODAY);
        // October 500 + November 500 - 2 x 20; December is still running
        assertEquals(960, b.due());
        assertEquals(Double.valueOf(500), b.monthSoFar());
        assertEquals(List.of("2026-11-04", "2026-11-11"), b.months().get(0).deductedDays());
    }

    @Test
    void aMonthStartedInsideIsPaidByItsDays() {
        // started on 20 November: November = 20 x paid days recorded
        ProjectWorker w = worker("MONTHLY", 500.0, LocalDate.of(2026, 11, 20), null);
        List<WorkerWages.Day> days = List.of(day("2026-11-20", true), day("2026-11-21", true), day("2026-11-22", false));
        WorkerBalance b = WorkerWages.of(w, days, List.of(), TODAY);
        assertEquals(40, b.due());
    }

    @Test
    void theMonthHeLeftIsDueOnceThatDayPassed() {
        ProjectWorker w = worker("MONTHLY", 500.0, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 10));
        List<WorkerWages.Day> days = List.of(day("2026-12-01", true), day("2026-12-02", true));
        WorkerBalance b = WorkerWages.of(w, days, List.of(), TODAY);
        // November 500 + December 2 days x 20
        assertEquals(540, b.due());
        assertNull(b.monthSoFar());
    }

    @Test
    void aFixedWorkerEarnsHisDoneJobs() {
        ProjectWorker w = worker("FIXED", null, null, null);
        w.setJobs(List.of(new WorkerJob("j1", "Paint the first floor", 300, LocalDate.of(2026, 12, 1)),
                new WorkerJob("j2", "Tiles", 200, null)));
        assertEquals(300, WorkerWages.of(w, List.of(), List.of(), TODAY).due());
    }

    @Test
    void paymentsInHisCurrencySettleTheWageAndMoreIsAnAdvance() {
        ProjectWorker w = worker("DAILY", 20.0, LocalDate.of(2026, 12, 1), null);
        List<WorkerWages.Payment> payments = List.of(
                new WorkerWages.Payment("w1", "USD", 30, false),
                new WorkerWages.Payment("w1", "USD", 100, true),   // cancelled
                new WorkerWages.Payment("w1", "SYP", 5000, false), // not his currency
                new WorkerWages.Payment("w2", "USD", 70, false));  // another worker
        WorkerBalance b = WorkerWages.of(w, List.of(day("2026-12-01", true)), payments, TODAY);
        assertEquals(20, b.due());
        assertEquals(30, b.paid());
        assertEquals(-10, b.balance());
    }
}