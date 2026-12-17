package com.mybudget.server.modules.project;

import com.mybudget.server.modules.User;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

// One day of one worker: PRESENT, ABSENT or LEAVE, and whether the day counts toward the
// wage ("paid day": not that the money was paid). One row per worker and day.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "project_attendance")
public class ProjectAttendance {
    @Id
    private String id;
    @DBRef
    private User user;
    private String projectId;
    private String workerId;
    private LocalDate date;
    private String status;
    private boolean paid;
    @CreatedDate
    private LocalDateTime createdAt;
}