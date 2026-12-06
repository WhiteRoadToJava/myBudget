package com.mybudget.server.dto.schedule;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.mybudget.server.modules.enums.ScheduleInterval;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

// A change to a schedule. A field left out (null) stays as it is.
// The type (income, expense, transfer, debt payment) can not change.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleUpdateRequest {
    private String name;
    private String description;
    private String category;
    private Set<ScheduleInterval> scheduleIntervalSet;
    private BigDecimal amountSend;
    private BigDecimal exChangeRate;
    private BigDecimal amountReceived;
    private LocalDateTime nextExecutionDate;
    @JsonAlias({"isActive", "active"})
    private Boolean active;
    // another account or currency, with the same rules as a new schedule
    private String sourceAccountId;
    private String destinationAccountId;
    private String sourceCurrency;
    private String destinationCurrency;
}
