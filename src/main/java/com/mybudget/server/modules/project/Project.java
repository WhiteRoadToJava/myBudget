package com.mybudget.server.modules.project;

import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.ProjectKind;
import com.mybudget.server.modules.enums.ProjectStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// A project that earns money (a car to sell, an excavator, land with partners...).
// It holds no money: incomes, expenses and transfers in the real accounts carry its id.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "projects")
public class Project {
    @Id
    private String id;
    @DBRef
    private User user;
    private String name;
    private ProjectKind kind;
    private ProjectStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    private String notes;
    // optional: what the user plans to spend, in one currency
    private Double budget;
    private String budgetCurrency;
    @CreatedDate
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
    // the partners (investors) and their shares of the profit; empty = no partners
    private List<ProjectPartner> partners = new ArrayList<>();
    // the people the project sells to (its own list) and what it sells
    private List<ProjectClient> clients = new ArrayList<>();
    // the workers of the project (phase 5A: the owner manages them)
    private List<ProjectWorker> workers = new ArrayList<>();
    private List<ProjectItem> items = new ArrayList<>();
}