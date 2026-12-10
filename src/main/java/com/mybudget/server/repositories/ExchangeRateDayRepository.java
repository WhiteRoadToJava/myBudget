package com.mybudget.server.repositories;

import com.mybudget.server.modules.ExchangeRateDay;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExchangeRateDayRepository extends MongoRepository<ExchangeRateDay, String> {
    Optional<ExchangeRateDay> findByUserIdAndFromCurrencyAndToCurrencyAndDay(String userId, String fromCurrency,
                                                                              String toCurrency, LocalDate day);

    // both directions of a pair since a day
    List<ExchangeRateDay> findByUserIdAndFromCurrencyInAndToCurrencyInAndDayGreaterThanEqual(
            String userId, Collection<String> from, Collection<String> to, LocalDate since);

    void deleteByUserIdAndFromCurrencyAndToCurrency(String userId, String fromCurrency, String toCurrency);
}
