package com.mybudget.server.modules.project;

import com.mybudget.server.modules.User;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDate;

// A message between a project's worker and its owner (phase 5B part B): one thread per worker.
// An objection is a worker's message about one day of his calendar or one payment; the owner
// marks it resolved. Kept with the owner's data (user = the owner of the project).
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "project_messages")
public class ProjectMessage {
    @Id
    private String id;
    // the owner of the project
    @DBRef
    private User user;
    private String projectId;
    private String workerId;
    // true = written by the worker, false = by the owner
    private boolean fromWorker;
    private String text;
    // MESSAGE | OBJECTION
    private String kind;
    // objections: DAY (aboutDate) or PAYMENT (aboutPaymentId, an expense of the project)
    private String aboutType;
    private LocalDate aboutDate;
    private String aboutPaymentId;
    // objections: OPEN | RESOLVED
    private String status;
    private Instant createdAt;
    // the other side has seen it
    private boolean read;
}