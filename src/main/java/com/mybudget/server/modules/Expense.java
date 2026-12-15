package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "expenses")
public class Expense {
    @Id
    private String id;
    private double amount;
    private String category;
    private String description;
    private Long number;     // the reference number shown to people and in the statement (ReferenceNumbers)
    // multi-currency (filled by scripts/migration; the services switch to it in the next phases)
    private String currency;
    @CreatedDate
    private LocalDateTime createdAt;
    private Boolean cancelled;
    private LocalDateTime cancelledAt;
    private String cancelReason;
    @DBRef
    private User user;
    @DBRef
    private Account account;
    private Map<String, String> image;
    // the file import that added this row (ImportService); null = typed in the app
    private String importId;
    private String type= "expense";
    // the project this row belongs to (ProjectService.linkFor); null = none
    private String projectId;
    // the partner paid this cost himself (it counts as his capital); null = none
    private String partnerId;
    // stock bought for an item of the project: how many units, and what they cost in the
    // item's currency (the amount itself unless the money went out in another currency)
    private String itemId;
    private Double quantity;
    private Double costAmount;
    // a payment to a worker of the project, and how much of his wage it settles in his
    // currency (the amount itself when paid in his currency)
    private String workerId;
    private Double settledAmount;
    private String settledCurrency;
}
