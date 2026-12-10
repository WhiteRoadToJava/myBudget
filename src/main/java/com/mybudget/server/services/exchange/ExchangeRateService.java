package com.mybudget.server.services.exchange;


import com.mybudget.server.dto.exchange.RateDayResponse;
import com.mybudget.server.modules.ExchangeRateDay;
import com.mybudget.server.repositories.ExchangeRateDayRepository;
import com.mybudget.server.dto.exchange.ExchangeRateRequest;
import com.mybudget.server.dto.exchange.ExchangeRateResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.ExchangeRate;
import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.ExchangeRateRepository;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExchangeRateService {
    private static final Pattern CODE = Pattern.compile(("[A-Z]{3}"));

    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateDayRepository exchangeRateDayRepository;
    private final UserUtils userUtils;

    public List<ExchangeRateResponse> list() {
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        return exchangeRateRepository.findAllByUserIdOrderByUpdatedAtDesc(authenticatedUser.getId())
                .stream().map(r -> toResponse(r, false))
                .toList();
    }

    public Optional<ExchangeRateResponse> latest(String from, String to) {
        User authenticateduser = userUtils.getCurrentAuthenticatedUser();
        String f = code(from);
        String t = code(to);
        if (f.equals(t)) {
            return Optional.empty();
        }
        Optional<ExchangeRate> direct = exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(authenticateduser.getId(), f, t);
        if (direct.isPresent()) {
            return Optional.of(toResponse(direct.get(), false));
        }
        return exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(authenticateduser.getId(), t, f )
                .map(r -> toResponse(r, true));
    }

    // the pair's rate for each day it was used or typed, in the direction asked for, oldest first
    public List<RateDayResponse> history(String from, String to, Integer days) {
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        String f = code(from);
        String t = code(to);
        if (f.equals(t)) {
            return List.of();
        }
        LocalDate since = LocalDate.now().minusDays(RateDays.days(days) - 1L);
        return RateDays.of(exchangeRateDayRepository.findByUserIdAndFromCurrencyInAndToCurrencyInAndDayGreaterThanEqual(
                authenticatedUser.getId(), List.of(f, t), List.of(f, t), since), f, t);
    }

    public ExchangeRateResponse add(ExchangeRateRequest request){
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        if (request.getRate() == null || request.getRate() <= 0) {
            throw new IllegalArgumentException("The exchange rate must be greater than zero ");
        }
        String from  = code(request.getFrom());
        String to = code(request.getTo());
        if (from.equals(to)){
            throw new IllegalArgumentException("the exchange rate needs two different currencies");
        }
        return toResponse(save(authenticatedUser, from, to, request.getRate(), null), false);
    }

    public void delete(String id){
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        ExchangeRate rate = exchangeRateRepository.findByIdAndUserId(id, authenticatedUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Exchange rate not found"));
        exchangeRateRepository.delete(rate);
        // the pair's history goes with it (both directions)
        exchangeRateDayRepository.deleteByUserIdAndFromCurrencyAndToCurrency(authenticatedUser.getId(),
                rate.getFromCurrency(), rate.getToCurrency());
        exchangeRateDayRepository.deleteByUserIdAndFromCurrencyAndToCurrency(authenticatedUser.getId(),
                rate.getToCurrency(), rate.getFromCurrency());
    }


    public void remember(User user, String from, String to, Double rate, Long transferNumber){
        if (user == null || from == null || to == null || from.equals(to) || rate == null || rate <= 0) {
            return;
        }
        try {
            save(user, from, to, rate, transferNumber);
        }catch (RuntimeException ignore){

        }
    }


    private ExchangeRate save(User user, String from, String to, Double rate, Long transferNumber){
        exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(user.getId(), to, from)
                .ifPresent(exchangeRateRepository::delete);
        ExchangeRate row = exchangeRateRepository.findByUserIdAndFromCurrencyAndToCurrency(user.getId(), from, to)
                .orElseGet(ExchangeRate::new);
        row.setUserId(user.getId());
        row.setFromCurrency(from);
        row.setToCurrency(to);
        row.setRate(rate);
        row.setUpdatedAt(LocalDateTime.now());
        row.setTransferNumber(transferNumber);
        ExchangeRate saved = exchangeRateRepository.save(row);
        try {
            rememberDay(user, from, to, rate, saved.getUpdatedAt());
        } catch (RuntimeException e) {
            // the history is a convenience: the rate itself is saved
            log.warn("Could not keep the day's rate {} -> {}: {}", from, to, e.getMessage());
        }
        return saved;
    }

    // one row per pair and day: the last rate of the day
    private void rememberDay(User user, String from, String to, double rate, LocalDateTime at) {
        LocalDate day = at.toLocalDate();
        // the same day saved the other way round is replaced by this one
        exchangeRateDayRepository.findByUserIdAndFromCurrencyAndToCurrencyAndDay(user.getId(), to, from, day)
                .ifPresent(exchangeRateDayRepository::delete);
        ExchangeRateDay row = exchangeRateDayRepository.findByUserIdAndFromCurrencyAndToCurrencyAndDay(
                user.getId(), from, to, day).orElseGet(ExchangeRateDay::new);
        row.setUserId(user.getId());
        row.setFromCurrency(from);
        row.setToCurrency(to);
        row.setDay(day);
        row.setRate(rate);
        row.setUpdatedAt(at);
        exchangeRateDayRepository.save(row);
    }

    private String code(String value){
        String code = value == null ? "" : value.trim().toUpperCase();
        if (!CODE.matcher(code).matches()){
            throw new IllegalArgumentException("A currency is a code of thee letter, like USD");
        }
        return code;
    }

    private ExchangeRateResponse toResponse(ExchangeRate r, boolean inverted){
        return inverted
                ? new ExchangeRateResponse(r.getId(), r.getToCurrency(), r.getFromCurrency(), 1.0 / r.getRate(),
                r.getUpdatedAt(), r.getTransferNumber(), true)
                : new ExchangeRateResponse(r.getId(), r.getFromCurrency(), r.getToCurrency(), r.getRate(),
                r.getUpdatedAt(), r.getTransferNumber(), false);
    }
}
