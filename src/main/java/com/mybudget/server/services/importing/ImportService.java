package com.mybudget.server.services.importing;

import com.mybudget.server.dto.category.CategoryResponse;
import com.mybudget.server.dto.importing.*;
import com.mybudget.server.exeptions.ConflictException;
import com.mybudget.server.exeptions.ImportRejectedException;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.*;
import com.mybudget.server.modules.enums.CategoryType;
import com.mybudget.server.repositories.AccountRepository;
import com.mybudget.server.services.account.AccountBalances;
import com.mybudget.server.services.category.CategoryService;
import com.mybudget.server.services.transactions.ReferenceNumbers;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

// Incomes and expenses from a file (CSV or Excel, read by the app): all rows or none,
// rows already there can be found first, and the whole import can be undone.
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportService {

    private final UserUtils userUtils;
    private final AccountRepository accountRepository;
    private final CategoryService categoryService;
    private final ReferenceNumbers referenceNumbers;
    private final MongoTemplate mongoTemplate;

    // the rows the user already has (same type, account, currency, amount, day and description)
    public ImportCheckResponse check(ImportRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        List<ImportRow> rows = rowsOf(request);
        Map<String, Account> accounts = accountsOf(rows, user);
        Map<String, List<String>> currencies = currenciesOf(accounts);

        List<String> keys = new ArrayList<>();
        LocalDate from = null;
        LocalDate to = null;
        for (ImportRow row : rows) {
            List<String> codes = row == null || row.accountId() == null ? null : currencies.get(row.accountId());
            String currency = codes == null ? null : ImportRules.currencyOf(row, codes);
            if (currency == null || row.amount() == null || row.date() == null) {
                keys.add(null);
                continue;
            }
            keys.add(ImportRules.key(row.type(), row.accountId(), currency, row.amount(), row.date(), row.description()));
            LocalDate day = row.date().toLocalDate();
            if (from == null || day.isBefore(from)) from = day;
            if (to == null || day.isAfter(to)) to = day;
        }
        if (from == null) return new ImportCheckResponse(List.of());

        Query query = new Query(Criteria.where("user").is(user)
                .and("createdAt").gte(from.atStartOfDay()).lt(to.plusDays(1).atStartOfDay()));
        List<String> existing = new ArrayList<>();
        for (Incomse income : mongoTemplate.find(query, Incomse.class)) {
            existing.add(ImportRules.key(ImportRules.INCOME, idOf(income.getAccount()), income.getCurrency(),
                    income.getAmount(), income.getCreatedAt(), income.getDescription()));
        }
        for (Expense expense : mongoTemplate.find(query, Expense.class)) {
            existing.add(ImportRules.key(ImportRules.EXPENSE, idOf(expense.getAccount()), expense.getCurrency(),
                    expense.getAmount(), expense.getCreatedAt(), expense.getDescription()));
        }
        return new ImportCheckResponse(ImportRules.duplicates(keys, existing));
    }

    public ImportBatchResponse importRows(ImportRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        List<ImportRow> rows = rowsOf(request);
        if (rows.isEmpty() || rows.size() > ImportRules.MAX_ROWS) {
            throw new ImportRejectedException("IMPORT_INVALID", List.of(new ImportError(-1, "SIZE")));
        }
        long today = mongoTemplate.count(new Query(Criteria.where("user").is(user)
                .and("createdAt").gte(LocalDate.now().atStartOfDay())), ImportBatch.class);
        if (today >= ImportRules.MAX_IMPORTS_PER_DAY) {
            throw new ImportRejectedException("IMPORT_LIMIT", List.of());
        }

        Map<String, Account> accounts = accountsOf(rows, user);
        Map<String, List<String>> currencies = currenciesOf(accounts);
        List<ImportError> errors = ImportRules.errors(rows, new ImportRules.Known(currencies,
                categoryKeys(CategoryType.INCOME), categoryKeys(CategoryType.EXPENSE), LocalDate.now()));
        if (!errors.isEmpty()) {
            throw new ImportRejectedException("IMPORT_INVALID", errors);
        }

        ImportBatch batch = new ImportBatch();
        batch.setUser(user);
        batch.setFileName(ImportRules.cleanText(request.fileName(), ImportRules.MAX_FILE_NAME));
        batch.setCreatedAt(LocalDateTime.now());
        batch = mongoTemplate.save(batch);

        try {
            List<Incomse> incomes = new ArrayList<>();
            List<Expense> expenses = new ArrayList<>();
            for (ImportRow row : rows) {
                Account account = accounts.get(row.accountId());
                String currency = ImportRules.currencyOf(row, currencies.get(row.accountId()));
                String category = row.category() == null || row.category().isBlank() ? null : row.category();
                String description = ImportRules.cleanText(row.description(), ImportRules.MAX_DESCRIPTION);
                if (ImportRules.INCOME.equals(row.type())) {
                    Incomse income = new Incomse();
                    income.setUser(user);
                    income.setAccount(account);
                    income.setCurrency(currency);
                    income.setAmount(row.amount());
                    income.setCategory(category);
                    income.setDescription(description);
                    income.setImportId(batch.getId());
                    income.setNumber(referenceNumbers.next(user));
                    incomes.add(income);
                    AccountBalances.change(account, currency, row.amount());
                } else {
                    Expense expense = new Expense();
                    expense.setUser(user);
                    expense.setAccount(account);
                    expense.setCurrency(currency);
                    expense.setAmount(row.amount());
                    expense.setCategory(category);
                    expense.setDescription(description);
                    expense.setImportId(batch.getId());
                    expense.setNumber(referenceNumbers.next(user));
                    expenses.add(expense);
                    AccountBalances.change(account, currency, -row.amount());
                }
            }
            // the first save gives them the time of today (@CreatedDate); the second the file's dates
            saveWithDates(incomes, rows, ImportRules.INCOME);
            saveWithDates(expenses, rows, ImportRules.EXPENSE);
            accountRepository.saveAll(accounts.values());

            batch.setIncomes(incomes.size());
            batch.setExpenses(expenses.size());
            return ImportBatchResponse.of(mongoTemplate.save(batch));
        } catch (RuntimeException e) {
            // all or nothing: the balances are saved last, so removing the rows is enough
            log.error("Import {} failed, its rows are removed: {}", batch.getId(), e.toString());
            Query mine = new Query(Criteria.where("importId").is(batch.getId()));
            mongoTemplate.remove(mine, Incomse.class);
            mongoTemplate.remove(mine, Expense.class);
            mongoTemplate.remove(batch);
            throw e;
        }
    }

    // the user's last imports, newest first
    public List<ImportBatchResponse> list() {
        User user = userUtils.getCurrentAuthenticatedUser();
        Query query = new Query(Criteria.where("user").is(user))
                .with(Sort.by(Sort.Direction.DESC, "createdAt")).limit(20);
        return mongoTemplate.find(query, ImportBatch.class).stream().map(ImportBatchResponse::of).toList();
    }

    // deletes every row of the import (also ones edited since) and gives the accounts their money back
    public ImportBatchResponse undo(String importId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        ImportBatch batch = mongoTemplate.findOne(new Query(Criteria.where("_id").is(importId).and("user").is(user)),
                ImportBatch.class);
        if (batch == null) throw new ResourceNotFoundException("Import not found");
        if (batch.getUndoneAt() != null) throw new ConflictException("The import was already undone");

        Query rowsQuery = new Query(Criteria.where("importId").is(importId).and("user").is(user));
        List<Incomse> incomes = mongoTemplate.find(rowsQuery, Incomse.class);
        List<Expense> expenses = mongoTemplate.find(rowsQuery, Expense.class);

        Map<String, Account> accounts = new HashMap<>();
        for (Incomse income : incomes) {
            giveBack(accounts, user, income.getAccount(), income.getCurrency(), income.getCancelled(), -income.getAmount());
        }
        for (Expense expense : expenses) {
            giveBack(accounts, user, expense.getAccount(), expense.getCurrency(), expense.getCancelled(), expense.getAmount());
        }
        mongoTemplate.remove(rowsQuery, Incomse.class);
        mongoTemplate.remove(rowsQuery, Expense.class);
        accountRepository.saveAll(accounts.values());

        batch.setUndoneAt(LocalDateTime.now());
        return ImportBatchResponse.of(mongoTemplate.save(batch));
    }

    // a cancelled row already gave its money back; a deleted account has no balance to fix
    private void giveBack(Map<String, Account> accounts, User user, Account rowAccount, String currency,
                          Boolean cancelled, double change) {
        if (Boolean.TRUE.equals(cancelled) || rowAccount == null) return;
        Account account = accounts.computeIfAbsent(rowAccount.getId(), id -> accountRepository.findByIdAndUser(id, user));
        if (account == null) {
            accounts.remove(rowAccount.getId());
            return;
        }
        String code = currency != null ? currency : AccountBalances.primaryCurrency(account);
        if (AccountBalances.find(account, code).isPresent()) {
            AccountBalances.change(account, code, change);
        }
    }

    private <T> void saveWithDates(List<T> saved, List<ImportRow> rows, String type) {
        if (saved.isEmpty()) return;
        List<T> first = new ArrayList<>(mongoTemplate.insertAll(saved));
        Iterator<ImportRow> dates = rows.stream().filter(r -> type.equals(r.type())).iterator();
        for (T row : first) {
            LocalDateTime date = dates.next().date();
            if (row instanceof Incomse income) income.setCreatedAt(date);
            if (row instanceof Expense expense) expense.setCreatedAt(date);
            mongoTemplate.save(row);
        }
    }

    private List<ImportRow> rowsOf(ImportRequest request) {
        return request == null || request.rows() == null ? List.of() : request.rows();
    }

    // only the user's own accounts; another user's id is simply not found
    private Map<String, Account> accountsOf(List<ImportRow> rows, User user) {
        Map<String, Account> accounts = new HashMap<>();
        rows.stream().filter(Objects::nonNull).map(ImportRow::accountId).filter(Objects::nonNull).distinct()
                .forEach(id -> {
                    Account account = accountRepository.findByIdAndUser(id, user);
                    if (account != null) accounts.put(id, account);
                });
        return accounts;
    }

    private Map<String, List<String>> currenciesOf(Map<String, Account> accounts) {
        Map<String, List<String>> currencies = new HashMap<>();
        accounts.forEach((id, account) -> currencies.put(id,
                AccountBalances.pockets(account).stream().map(CurrencyBalance::getCurrency).toList()));
        return currencies;
    }

    private Set<String> categoryKeys(CategoryType type) {
        return categoryService.getCategories().stream()
                .filter(c -> c.type() == type)
                .map(CategoryResponse::key)
                .collect(Collectors.toSet());
    }

    private static String idOf(Account account) {
        return account == null ? null : account.getId();
    }
}
