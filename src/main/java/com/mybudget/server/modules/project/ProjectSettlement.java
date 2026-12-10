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

// One partner paid another partner of the project (they settle up between them).
// It moves no money of the user's accounts: when the money also went between the user's
// accounts, that is an ordinary transfer, and transferId points to it.
// For the partners' numbers: the payer's "received" goes down, the receiver's goes up.
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "project_settlements")
public class ProjectSettlement {
    @Id
    private String id;
    @DBRef
    private User user;
    private String projectId;
    private String fromPartnerId;
    private String toPartnerId;
    private double amount;
    private String currency;
    private LocalDate date;
    private String note;
    private String transferId;
    @CreatedDate
    private LocalDateTime createdAt;
}
