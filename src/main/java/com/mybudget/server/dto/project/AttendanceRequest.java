package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// One day of one worker (PUT /projects/{id}/attendance). paid null = by the status:
// PRESENT counts toward the wage, ABSENT and LEAVE do not.
@Getter
@Setter
@NoArgsConstructor
public class AttendanceRequest {
    private String workerId;
    private LocalDate date;
    private String status;
    private Boolean paid;
}