package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

// A client of one project (each project has its own list; the same person may be in several)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectClient {
    private String id;
    private String name;
    private String phone;
    private String notes;
    // optional: when he should pay what he owes; the day before and the day after, the user is notified
    private LocalDate dueDate;
    // the last time the user sent him a reminder from the app (WhatsApp)
    private LocalDateTime remindedAt;

    public ProjectClient(String id, String name, String phone, String notes) {
        this(id, name, phone, notes, null, null);
    }
}
