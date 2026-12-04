package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// One partner in PUT /projects/{id}/partners; no id = a new partner
@Getter
@Setter
@NoArgsConstructor
public class PartnerRequest {
    private String id;
    private String name;
    private String accountId;
    private Double share;
}