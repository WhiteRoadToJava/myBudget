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

// A sale line or a piece of work for a client: what he owes. No money moves here; the money
// comes as an income linked to the client (a payment). itemId empty = a quick sale (description).
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "project_sales")
public class ProjectSale {
    @Id
    private String id;
    @DBRef
    private User user;
    private String projectId;
    private String clientId;
    private String itemId;
    private String description;
    private LocalDate date;
    private double quantity;
    private double unitPrice;
    private double amount;
    private String currency;
    private String note;
    @CreatedDate
    private LocalDateTime createdAt;
}