package com.mybudget.server.repositories;

import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ExpenseRepository extends MongoRepository<Expense, String> {
    List<Expense> findAllByUser(User user);
    List<Expense> findAllByAccount(Account account);
    boolean existsByUserAndCategory(User user, String category);
    void deleteAllByAccount(Account account);
    long countByUser(User user);

    List<Expense> findAllByUserAndProjectId(User user, String projectId);
    List<Expense> findAllByUserAndProjectIdIsNotNull(User user);

    List<Expense> findByUserAndCreatedAtBetween(User user, LocalDateTime date1, LocalDateTime date2);
}

