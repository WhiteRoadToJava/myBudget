// ItemRequest.java
package com.mybudget.server.dto.project;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// One item in PUT /projects/{id}/items; no id = a new item
@Getter
@Setter
@NoArgsConstructor
public class ItemRequest {
    private String id;
    private String name;
    private String unit;
    private String unitLabel;
    private String currency;
    private Double price;
    private Boolean trackStock;
}