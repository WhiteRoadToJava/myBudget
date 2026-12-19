package com.mybudget.server.dto.project;

// For the owner's workers table: messages of a worker he has not read, and objections still open
public record WorkerInbox(String workerId, long unread, long openObjections) {
}