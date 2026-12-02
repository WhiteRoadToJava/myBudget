package com.mybudget.server.dto.incomse;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class IncomseRequset {
    private double amount;
    private String category;
    private User user;
    private Account account;
    private  String description;
    private LocalDateTime createdAt;
    private Map<String, String> image;
    // which currency of the account; empty = the account's first currency
    private String currency;
    // a project of the user ("" or null = none)
    private String projectId;
    // a partner of that project ("" or null = none)
    private String partnerId;
    // a payment from a client of the project; it settles settledAmount in settledCurrency of
    // his debt (same as amount/currency unless the money came in another currency)
    private String clientId;
    private Double settledAmount;
    private String settledCurrency;
}
