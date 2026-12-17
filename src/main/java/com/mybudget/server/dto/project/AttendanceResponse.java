package com.mybudget.server.dto.project;

import java.time.LocalDate;

public record AttendanceResponse(String id, String workerId, LocalDate date, String status, boolean paid) {
}