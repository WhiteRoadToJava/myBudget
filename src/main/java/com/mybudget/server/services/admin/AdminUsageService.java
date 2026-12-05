package com.mybudget.server.services.admin;

import com.mybudget.server.dto.admin.UserUsage;
import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.*;
import com.mybudget.server.util.Quotas;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Counts what every user has stored. One count per collection and user:
// fine for hundreds of users; with many thousands, count with one aggregation per collection.
@Service
@RequiredArgsConstructor
public class AdminUsageService {
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final ScheduleRepository scheduleRepository;
    private final DebtRepository debtRepository;
    private final IncomseRepository incomseRepository;
    private final ExpenseRepository expenseRepository;
    private final TransferRepository transferRepository;
    private final DebtMovementRepository debtMovementRepository;

    public List<UserUsage> topUsers(int size) {
        List<UserUsage> all = userRepository.findAll().stream().map(this::usageOf).toList();
        return UsageRanking.top(all, size);
    }

    private UserUsage usageOf(User user) {
        long transactions = incomseRepository.countByUser(user)
                + expenseRepository.countByUser(user)
                + transferRepository.countByUser(user)
                + debtMovementRepository.countByUser(user);
        String name = Stream.of(user.getFirstName(), user.getLastName())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(" "));
        return UserUsage.of(
                user.getId(),
                user.getUsername(),
                name,
                !Boolean.FALSE.equals(user.getEnabled()),
                accountRepository.countByUser(user),
                categoryRepository.countByUser(user),
                scheduleRepository.countByUser(user),
                        debtRepository.countByUser(user),
                        transactions)
                .withLimits(Map.of(
                        "accounts", Quotas.max(user, "accounts"),
                        "categories", Quotas.max(user, "categories"),
                        "schedules", Quotas.max(user, "schedules"),
                        "debts", Quotas.max(user, "debts")));
    }
}