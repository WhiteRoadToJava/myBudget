package com.mybudget.server.services.importing;

import com.mybudget.server.dto.importing.ImportError;
import com.mybudget.server.dto.importing.ImportRow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

// The checks of a file import, without the database, so they can be tested alone.
public final class ImportRules {

    public static final int MAX_ROWS = 1000;
    public static final int MAX_IMPORTS_PER_DAY = 10;
    public static final int MAX_DESCRIPTION = 500;
    public static final int MAX_FILE_NAME = 120;
    public static final String INCOME = "incomse";
    public static final String EXPENSE = "expense";

    private ImportRules() {
    }

    // what the server knows about the user, for the checks
    public record Known(Map<String, List<String>> currenciesByAccount,
                        Set<String> incomeCategories,
                        Set<String> expenseCategories,
                        LocalDate today) {
    }

    // every problem in the rows; empty = all of them can be saved
    public static List<ImportError> errors(List<ImportRow> rows, Known known) {
        List<ImportError> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            String code = problem(rows.get(i), known);
            if (code != null) errors.add(new ImportError(i, code));
        }
        return errors;
    }

    static String problem(ImportRow row, Known known) {
        if (row == null) return "EMPTY";
        if (!INCOME.equals(row.type()) && !EXPENSE.equals(row.type())) return "TYPE";
        List<String> currencies = row.accountId() == null ? null : known.currenciesByAccount().get(row.accountId());
        if (currencies == null || currencies.isEmpty()) return "ACCOUNT";
        if (currencyOf(row, currencies) == null) return "CURRENCY";
        if (row.amount() == null || !Double.isFinite(row.amount()) || row.amount() <= 0 || row.amount() >= 1e12) return "AMOUNT";
        if (row.date() == null) return "DATE";
        if (row.date().toLocalDate().isAfter(known.today())) return "FUTURE";
        if (row.category() != null && !row.category().isBlank()) {
            Set<String> keys = INCOME.equals(row.type()) ? known.incomeCategories() : known.expenseCategories();
            if (!keys.contains(row.category())) return "CATEGORY";
        }
        if (row.description() != null && row.description().length() > MAX_DESCRIPTION) return "DESCRIPTION";
        return null;
    }

    // the row's currency in its account: the one in the file, or the account's first one; null if the account lacks it
    public static String currencyOf(ImportRow row, List<String> accountCurrencies) {
        if (row.currency() == null || row.currency().isBlank()) {
            return accountCurrencies.isEmpty() ? null : accountCurrencies.get(0);
        }
        String code = row.currency().trim().toUpperCase(Locale.ROOT);
        return accountCurrencies.stream().filter(code::equalsIgnoreCase).findFirst().orElse(null);
    }

    // the same row: type, account, currency, amount (in cents), day and description (case and spaces ignored)
    public static String key(String type, String accountId, String currency, double amount,
                             LocalDateTime date, String description) {
        String text = description == null ? "" : description.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return String.join("|", type, String.valueOf(accountId), String.valueOf(currency).toUpperCase(Locale.ROOT),
                String.valueOf(Math.round(amount * 100)), date == null ? "" : date.toLocalDate().toString(), text);
    }

    // the rows already there: each existing row matches one row of the file, so a file with
    // two equal rows and one of them saved before has one duplicate, not two
    public static List<Integer> duplicates(List<String> rowKeys, Collection<String> existingKeys) {
        Map<String, Integer> left = new HashMap<>();
        for (String key : existingKeys) left.merge(key, 1, Integer::sum);
        List<Integer> duplicates = new ArrayList<>();
        for (int i = 0; i < rowKeys.size(); i++) {
            String key = rowKeys.get(i);
            if (key == null) continue;
            Integer count = left.get(key);
            if (count != null && count > 0) {
                duplicates.add(i);
                left.put(key, count - 1);
            }
        }
        return duplicates;
    }

    public static String cleanText(String text, int max) {
        if (text == null || text.isBlank()) return null;
        String trimmed = text.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }
}
