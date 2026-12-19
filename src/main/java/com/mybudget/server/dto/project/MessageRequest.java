package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// A new message. The worker may send kind OBJECTION about a DAY (aboutDate) or a PAYMENT
// (aboutPaymentId); the owner only writes messages (resolving is its own request).
@Getter
@Setter
@NoArgsConstructor
public class MessageRequest {
    private String text;
    private String kind;
    private String aboutType;
    private LocalDate aboutDate;
    private String aboutPaymentId;
}