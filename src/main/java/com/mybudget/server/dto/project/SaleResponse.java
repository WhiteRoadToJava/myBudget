// SaleResponse.java
package com.mybudget.server.dto.project;

import java.time.LocalDate;

public record SaleResponse(String id, String clientId, String itemId, String description, LocalDate date,
                           double quantity, double unitPrice, double amount, String currency, String note) {
}