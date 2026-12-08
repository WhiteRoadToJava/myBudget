// ClientBalance.java
package com.mybudget.server.dto.project;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ClientBalance(String id, String name, String phone, String notes, List<ClientAmount> amounts,
                            LocalDate dueDate, LocalDateTime remindedAt) {
}