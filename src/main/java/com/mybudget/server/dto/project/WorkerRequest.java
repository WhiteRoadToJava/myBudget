package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

// One worker in PUT /projects/{id}/workers; no id = a new worker (the same for jobs)
@Getter
@Setter
@NoArgsConstructor
public class WorkerRequest {
    private String id;
    private String name;
    private String phone;
    private String payType;
    private String currency;
    private Double rate;
    private Integer workDaysPerMonth;
    private LocalDate startDate;
    private LocalDate endDate;
    private String notes;
    private List<JobRequest> jobs;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class JobRequest {
        private String id;
        private String description;
        private Double amount;
        private LocalDate doneDate;
    }
}