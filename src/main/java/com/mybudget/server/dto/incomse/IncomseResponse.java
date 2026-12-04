package com.mybudget.server.dto.incomse;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.User;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;


@Getter
@Setter
@AllArgsConstructor
public class IncomseResponse {
    private String id;
    private double amount;
    private String category;
    private User user;
    private Account account;
    private String type = "incomse";
    private LocalDateTime createAt;
    private Map<String, String> image;
    private String description;
    private String currency;
    // the project of the row, null = none (sent back on update, so the link is kept)
    private String projectId;
    private String partnerId;
    // a payment from a client of the project; it settles settledAmount in settledCurrency of
    // his debt (same as amount/currency unless the money came in another currency)
    private String clientId;
    private Double settledAmount;
    private String settledCurrency;
}