package com.mybudget.server.dto.project;

// One item's numbers, in the item's currency: bought and sold units, what is left, the average
// cost of a unit (all purchases), the cost of what was sold, its sales, its profit and the value
// of the stock left (left × average cost). left below zero: sold more than recorded as bought.
public record ItemStock(String id, String name, String currency, boolean trackStock, double bought, double sold,
                        double left, double averageCost, double costOfSold, double sales, double profit,
                        double stockValue) {
}
