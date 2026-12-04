package com.mybudget.server.modules.project;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// What a project sells: an hour of work, a trip, a can of oil...
// unit: one of ProjectLists.UNITS; with OTHER, unitLabel is the user's own word.
// price: the default price of one unit (the sale can change it).
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectItem {
    private String id;
    private String name;
    private String unit;
    private String unitLabel;
    private String currency;
    private Double price;
    // goods with a stock (cans, a car); off for work by the hour or the trip
    private boolean trackStock;
}