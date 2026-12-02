// ClientAmount.java
package com.mybudget.server.dto.project;

// A client's money in one currency: sold = his sale lines, paid = his payments (in this
// currency, after the exchange rate), due = sold - paid (below zero: he paid ahead)
public record ClientAmount(String currency, double sold, double paid, double due) {
}