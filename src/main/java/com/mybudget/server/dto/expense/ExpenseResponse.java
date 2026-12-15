package com.mybudget.server.dto.expense;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Setter
@Getter
@AllArgsConstructor
public class ExpenseResponse {
    private String id;
    private double amount;
    private String category;
    private LocalDateTime createdAt;
    private User user;
    private Account account;
    private Map<String, String> image;
    private String description;
    private String currency;
    // the project of the row, null = none (sent back on update, so the link is kept)
    private String projectId;
    private String partnerId;
    private String itemId;
    private Double quantity;
    private Double costAmount;
    // a payment to a worker of the project, and how much of his wage it settles in his
    // currency (the amount itself when paid in his currency)
    private String workerId;
    private Double settledAmount;
    private String settledCurrency;

}
