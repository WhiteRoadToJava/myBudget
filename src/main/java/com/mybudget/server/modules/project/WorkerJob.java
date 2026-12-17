package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// A job agreed with a FIXED worker ("paint the first floor" for 300): due once done
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WorkerJob {
    private String id;
    private String description;
    private double amount;
    // null = not done yet
    private LocalDate doneDate;
}