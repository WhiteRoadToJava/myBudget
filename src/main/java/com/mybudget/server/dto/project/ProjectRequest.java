package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class ProjectRequest {
    private String name;
    // DEAL, SERVICE, TRADING or MIXED; empty = MIXED
    private String kind;
    private LocalDate startDate;
    private LocalDate endDate;
    private String notes;
    // optional; with a budget its currency is needed
    private Double budget;
    private String budgetCurrency;
}