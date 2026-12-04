// SaleRequest.java
package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// A sale line: a client, an item (or a description for a quick sale), quantity × unit price
@Getter
@Setter
@NoArgsConstructor
public class SaleRequest {
    private String clientId;
    private String itemId;
    private String description;
    private LocalDate date;
    private Double quantity;
    private Double unitPrice;
    private String currency;
    private String note;
}