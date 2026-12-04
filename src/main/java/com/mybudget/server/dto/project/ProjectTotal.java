package com.mybudget.server.dto.project;

// A project's money in one currency (cancelled rows left out):
// moneyIn = incomes + fees received, moneyOut = expenses + fees paid, profit = in - out
public record ProjectTotal(String currency, double moneyIn, double moneyOut, double profit) {
}