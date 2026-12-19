package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientRequest;
import com.mybudget.server.dto.project.ItemRequest;
import com.mybudget.server.modules.project.ProjectClient;
import com.mybudget.server.modules.project.ProjectItem;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

// Checks the clients and items lists the user sends; throws IllegalArgumentException (400).
// The currency of an item is checked by the service (CurrencyCatalog).
public final class ProjectLists {

    public static final int MAX_CLIENTS = 500;
    public static final int MAX_ITEMS = 200;
    public static final int NAME_MAX = 100;
    public static final int PHONE_MAX = 30;
    public static final int NOTES_MAX = 500;
    public static final int UNIT_LABEL_MAX = 20;
    public static final List<String> UNITS =
            List.of("PIECE", "HOUR", "DAY", "TRIP", "KG", "TON", "LITER", "METER", "SQUARE_METER", "OTHER");

    private ProjectLists() {
    }

    public static List<ProjectClient> clients(List<ClientRequest> requested) {
        List<ClientRequest> list = requested == null ? List.of() : requested;
        if (list.size() > MAX_CLIENTS) throw new IllegalArgumentException("At most " + MAX_CLIENTS + " clients");
        List<ProjectClient> clients = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (ClientRequest c : list) {
            String name = required(c.getName(), NAME_MAX, "client's name");
            String id = idOf(c.getId());
            if (!ids.add(id)) throw new IllegalArgumentException("The same client twice");
            clients.add(new ProjectClient(id, name, optional(c.getPhone(), PHONE_MAX, "phone"),
                    optional(c.getNotes(), NOTES_MAX, "notes"), dueDate(c.getDueDate()), null));
        }
        NameRules.requireUnique(clients.stream().map(ProjectClient::getName).toList());
        return clients;
    }

    // a due date between 2000 and 2100 (a typo like 0202 would never remind)
    static java.time.LocalDate dueDate(java.time.LocalDate date) {
        if (date == null) return null;
        if (date.getYear() < 2000 || date.getYear() > 2100) throw new IllegalArgumentException("Choose a real due date");
        return date;
    }

    public static List<ProjectItem> items(List<ItemRequest> requested) {
        List<ItemRequest> list = requested == null ? List.of() : requested;
        if (list.size() > MAX_ITEMS) throw new IllegalArgumentException("At most " + MAX_ITEMS + " items");
        List<ProjectItem> items = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (ItemRequest i : list) {
            String name = required(i.getName(), NAME_MAX, "item's name");
            String id = idOf(i.getId());
            if (!ids.add(id)) throw new IllegalArgumentException("The same item twice");
            String unit = unit(i.getUnit());
            String unitLabel = "OTHER".equals(unit) ? required(i.getUnitLabel(), UNIT_LABEL_MAX, "unit") : null;
            Double price = i.getPrice();
            if (price != null && (price.isNaN() || price.isInfinite() || price < 0)) {
                throw new IllegalArgumentException("The price cannot be below zero");
            }
            String currency = i.getCurrency() == null || i.getCurrency().isBlank() ? null : i.getCurrency().trim();
            if (currency == null) throw new IllegalArgumentException("An item needs a currency");
            items.add(new ProjectItem(id, name, unit, unitLabel, currency, price, Boolean.TRUE.equals(i.getTrackStock())));
        }
        NameRules.requireUnique(items.stream().map(ProjectItem::getName).toList());
        return items;
    }

    // empty = PIECE
    static String unit(String unit) {
        if (unit == null || unit.isBlank()) return "PIECE";
        String u = unit.trim().toUpperCase(Locale.ROOT);
        if (!UNITS.contains(u)) throw new IllegalArgumentException("Unknown unit: " + unit);
        return u;
    }

    private static String idOf(String id) {
        return id == null || id.isBlank() ? UUID.randomUUID().toString() : id.trim();
    }

    private static String required(String value, int max, String what) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) throw new IllegalArgumentException("The " + what + " is empty");
        if (v.length() > max) throw new IllegalArgumentException("The " + what + " is too long");
        return v;
    }

    private static String optional(String value, int max, String what) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        if (v.length() > max) throw new IllegalArgumentException("The " + what + " is too long");
        return v;
    }
}