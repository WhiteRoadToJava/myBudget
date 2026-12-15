package com.mybudget.server.dto.expense;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseRequest {
    private double amount;
    private String category;
    private User user;
    private Account account;
    private String description;
    private LocalDateTime createdAt;
    private Map<String, String> image;
    // which currency of the account; empty = the account's first currency
    private String currency;
    // a project of the user ("" or null = none)
    private String projectId;
    // a partner of that project ("" or null = none)
    private String partnerId;
    // stock bought for an item of the project: how many units, and what they cost in the
    // item's currency (the amount itself unless the money went out in another currency)
    private String itemId;
    private Double quantity;
    private Double costAmount;
    private String workerId;
    private Double settledAmount;
}
