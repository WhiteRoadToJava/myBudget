// SalesTotal.java
package com.mybudget.server.dto.project;

// A project's sales in one currency: sales = all sale lines, paid = what the clients paid,
// owed = sales - paid, salesProfit = sales - money out (profit counting what is still owed)
public record SalesTotal(String currency, double sales, double paid, double owed, double salesProfit) {
}