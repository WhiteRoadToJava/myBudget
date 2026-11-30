package com.mybudget.server.dto.incomse;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@AllArgsConstructor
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
}
