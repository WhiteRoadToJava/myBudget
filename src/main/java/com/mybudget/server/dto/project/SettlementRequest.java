package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// A settlement: partner `fromPartnerId` paid `amount` to partner `toPartnerId`.
// transferId: the transfer between the user's accounts that moved the money, if there was one.
@Getter
@Setter
@NoArgsConstructor
public class SettlementRequest {
    private String fromPartnerId;
    private String toPartnerId;
    private Double amount;
    private String currency;
    private LocalDate date;
    private String note;
    private String transferId;
}
