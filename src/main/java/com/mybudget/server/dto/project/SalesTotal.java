package com.mybudget.server.dto.project;

// A project's sales in one currency: sales = all sale lines, paid = what the clients paid,
// owed = sales - paid, salesProfit = sales - money out (profit counting what is still owed).
// With stock: costOfSold = average cost of the units sold, runningCosts = money out that did not
// buy stock, profit = sales - costOfSold - runningCosts (stock still on hand is not a loss).
public record SalesTotal(String currency, double sales, double paid, double owed, double salesProfit,
                         double costOfSold, double runningCosts, double profit) {
}
