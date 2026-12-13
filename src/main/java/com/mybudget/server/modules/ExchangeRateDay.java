package com.mybudget.server.modules;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

// The rate of one pair on one day: the last one used or typed that day (a transfer between two
// currencies, or a rate added by hand). exchange_rate keeps only the latest rate of each pair;
// this keeps one per day, so the user can see how a rate moved.
@Data
@NoArgsConstructor
@Document(collection = "exchange_rate_days")
@CompoundIndex(name = "user_pair_day", def = "{'userId': 1, 'fromCurrency': 1, 'toCurrency': 1, 'day': 1}", unique = true)
public class ExchangeRateDay {
    @Id
    private String id;
    private String userId;
    private String fromCurrency;
    private String toCurrency;
    private LocalDate day;
    private double rate;
    private LocalDateTime updatedAt;
}
