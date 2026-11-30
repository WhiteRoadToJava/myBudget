package com.mybudget.server.dto.project;

// A partner's money in one currency:
// capital = what he put in (transfers marked capital + costs he paid himself)
// profitShare = his percent of the project's profit in this currency
// received = what he got (transfers marked distribution + income he took himself)
// due = capital + profitShare - received (below zero: he got more than his part)
public record PartnerAmount(String currency, double capital, double profitShare, double received, double due) {
}