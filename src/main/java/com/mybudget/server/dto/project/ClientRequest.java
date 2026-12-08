// ClientRequest.java
package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// One client in PUT /projects/{id}/clients; no id = a new client
@Getter
@Setter
@NoArgsConstructor
public class ClientRequest {
    private String id;
    private String name;
    private String phone;
    private String notes;
    // optional: when he should pay; null = no date
    private LocalDate dueDate;
}