package com.mybudget.server.modules;


import com.mybudget.server.modules.enums.ScheduleInterval;
import com.mybudget.server.modules.enums.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "schedules")
public class Schedule {
    @Id
    private  String id;
    private  String name;
    private String description;;
    @DBRef
    private  Account sourceAccount;
    @DBRef
    private  Account destinationAccount;
    @DBRef
    private  User user;
    // multi-currency (filled by scripts/migration; the services switch to it in the next phases)
    private String sourceCurrency;
    private String destinationCurrency;
    private String category;
    private Set<TransactionType> transactionTypes;
    private  Set<ScheduleInterval> scheduleIntervals;
    private BigDecimal amountSend;
    private BigDecimal exChangeRate;
    private BigDecimal amountReceived;
    private String debtId;
    private LocalDateTime nextExecutionDate ;
    // the day of the month to keep (monthly and yearly); null for old schedules = the current day
    private Integer anchorDay;
    private boolean isActive;
    @CreatedDate
    private LocalDateTime createdAt;
    @LastModifiedDate
    private LocalDateTime updatedAt;
}
