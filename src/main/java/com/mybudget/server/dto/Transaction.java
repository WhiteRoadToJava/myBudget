package com.mybudget.server.dto;

import com.mybudget.server.modules.Account;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class Transaction {
    private String id;
    private double amount;
    private String category;
    private Account sourceAccount;
    private Account destinationAccount;
    private String type;
    private LocalDateTime createdAt;
    private String description;
    private Map<String, String> image;
    private String debtId;
    // the currency of the money moved on this row's account
    private String currency;
    private boolean cancelled;
    private LocalDateTime cancelledAt;
    private String cancelReason;
    private Long number;
    private boolean reversal;
    // the project of the row, null = none
    private String projectId;
    // the partner of the row and, for a transfer, CAPITAL or DISTRIBUTION
    private String partnerId;
    private String partnerRole;
    // an income from a client of the project, and how much of his debt it settles
    private String clientId;
    private Double settledAmount;
    private String settledCurrency;
    // an expense that bought stock of a project item: how many, and the cost in the item's currency
    private String itemId;
    private Double quantity;
    private Double costAmount;


    public Transaction(String id, double amount, String category, Account sourceAccount,
                       Account destinationAccount, String type, LocalDateTime createdAt,
                       String description, Map<String, String> image) {
        this(id, amount, category, sourceAccount, destinationAccount, type, createdAt, description, image, null, null, false, null, null, null, false, null, null, null, null, null, null, null, null, null);
    }
}