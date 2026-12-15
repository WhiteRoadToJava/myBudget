package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// A worker of one project (each project has its own list, like clients).
// payType: MONTHLY (rate = salary per month), DAILY (rate = pay per paid day),
// FIXED (no rate: agreed jobs, each due once done).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectWorker {
    private String id;
    private String name;
    private String phone;
    private String payType;
    private String currency;
    private Double rate;
    // MONTHLY: the working days of a month, to price one day (salary / workDaysPerMonth)
    private Integer workDaysPerMonth;
    private LocalDate startDate;
    // he left the project; null = still working
    private LocalDate endDate;
    private String notes;
    // FIXED: the agreed jobs
    private List<WorkerJob> jobs = new ArrayList<>();
}