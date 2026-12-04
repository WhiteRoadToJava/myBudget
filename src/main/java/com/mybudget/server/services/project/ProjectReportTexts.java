package com.mybudget.server.services.project;

import java.util.Map;

// The words of the client statement and the project report (ar, en, sv); Arabic when unknown.
// Direction and language come from PartnerStatementTexts.
public final class ProjectReportTexts {

    private ProjectReportTexts() {
    }

    private static final Map<String, Map<String, String>> TEXTS = Map.of(
            "ar", Map.ofEntries(
                    Map.entry("clientTitle", "كشف حساب زبون"), Map.entry("reportTitle", "تقرير مشروع"),
                    Map.entry("printed", "طُبع بتاريخ"), Map.entry("project", "المشروع"), Map.entry("client", "الزبون"),
                    Map.entry("phone", "الهاتف"), Map.entry("currency", "العملة"), Map.entry("sold", "اشترى"),
                    Map.entry("paid", "دفع"), Map.entry("due", "المتبقي عليه"), Map.entry("paidAhead", "دفع مقدماً"),
                    Map.entry("date", "التاريخ"), Map.entry("operation", "العملية"), Map.entry("description", "البيان"),
                    Map.entry("amount", "المبلغ"), Map.entry("balance", "الرصيد"), Map.entry("sale", "بيع"),
                    Map.entry("payment", "دفعة"), Map.entry("noLines", "لا توجد حركات"),
                    Map.entry("status", "الحالة"), Map.entry("active", "نشط"), Map.entry("closed", "مغلق"),
                    Map.entry("dates", "المدة"), Map.entry("money", "المال"), Map.entry("moneyIn", "الوارد"),
                    Map.entry("moneyOut", "الخارج"), Map.entry("cashProfit", "الربح النقدي"),
                    Map.entry("sales", "المبيعات"), Map.entry("salesTotal", "المبيعات"), Map.entry("owed", "المتبقي على الزبائن"),
                    Map.entry("salesProfit", "الربح مع ما هو مستحق"), Map.entry("stockProfit", "الربح على المباع"),
                    Map.entry("costOfSold", "كلفة المباع"), Map.entry("runningCosts", "مصاريف التشغيل"),
                    Map.entry("stock", "المخزون"), Map.entry("item", "الصنف"), Map.entry("bought", "اشتُري"),
                    Map.entry("soldUnits", "بيع"), Map.entry("left", "الباقي"), Map.entry("averageCost", "متوسط الكلفة"),
                    Map.entry("profit", "الربح"), Map.entry("stockValue", "قيمة المخزون"), Map.entry("clients", "الزبائن"),
                    Map.entry("partners", "الشركاء"), Map.entry("partner", "الشريك"), Map.entry("share", "الحصة"),
                    Map.entry("capital", "رأس المال"), Map.entry("profitShare", "حصته من الربح"),
                    Map.entry("received", "استلم"), Map.entry("partnerDue", "الباقي له"),
                    Map.entry("budget", "الميزانية"), Map.entry("spent", "صُرف"), Map.entry("notes", "ملاحظات"),
                    Map.entry("noMoney", "لا توجد حركات مال بعد"),
                    Map.entry("cashRule", "الربح النقدي = الوارد − الخارج، والمُلغى لا يُحسب"),
                    Map.entry("clientRule", "المتبقي عليه = ما اشترى − ما دفع، لكل عملة")),
            "en", Map.ofEntries(
                    Map.entry("clientTitle", "Client statement"), Map.entry("reportTitle", "Project report"),
                    Map.entry("printed", "Printed"), Map.entry("project", "Project"), Map.entry("client", "Client"),
                    Map.entry("phone", "Phone"), Map.entry("currency", "Currency"), Map.entry("sold", "Bought"),
                    Map.entry("paid", "Paid"), Map.entry("due", "Still owes"), Map.entry("paidAhead", "Paid ahead"),
                    Map.entry("date", "Date"), Map.entry("operation", "Operation"), Map.entry("description", "Description"),
                    Map.entry("amount", "Amount"), Map.entry("balance", "Balance"), Map.entry("sale", "Sale"),
                    Map.entry("payment", "Payment"), Map.entry("noLines", "No lines"),
                    Map.entry("status", "Status"), Map.entry("active", "Active"), Map.entry("closed", "Closed"),
                    Map.entry("dates", "Dates"), Map.entry("money", "Money"), Map.entry("moneyIn", "Money in"),
                    Map.entry("moneyOut", "Money out"), Map.entry("cashProfit", "Cash profit"),
                    Map.entry("sales", "Sales"), Map.entry("salesTotal", "Sales"), Map.entry("owed", "Still owed"),
                    Map.entry("salesProfit", "Profit counting what is owed"), Map.entry("stockProfit", "Profit on what was sold"),
                    Map.entry("costOfSold", "Cost of sold"), Map.entry("runningCosts", "Running costs"),
                    Map.entry("stock", "Stock"), Map.entry("item", "Item"), Map.entry("bought", "Bought"),
                    Map.entry("soldUnits", "Sold"), Map.entry("left", "Left"), Map.entry("averageCost", "Average cost"),
                    Map.entry("profit", "Profit"), Map.entry("stockValue", "Stock value"), Map.entry("clients", "Clients"),
                    Map.entry("partners", "Partners"), Map.entry("partner", "Partner"), Map.entry("share", "Share"),
                    Map.entry("capital", "Capital"), Map.entry("profitShare", "Part of the profit"),
                    Map.entry("received", "Received"), Map.entry("partnerDue", "Still due"),
                    Map.entry("budget", "Budget"), Map.entry("spent", "Spent"), Map.entry("notes", "Notes"),
                    Map.entry("noMoney", "No money moved yet"),
                    Map.entry("cashRule", "Cash profit = money in − money out; cancelled rows count for nothing"),
                    Map.entry("clientRule", "Still owes = bought − paid, per currency")),
            "sv", Map.ofEntries(
                    Map.entry("clientTitle", "Kundutdrag"), Map.entry("reportTitle", "Projektrapport"),
                    Map.entry("printed", "Utskrivet"), Map.entry("project", "Projekt"), Map.entry("client", "Kund"),
                    Map.entry("phone", "Telefon"), Map.entry("currency", "Valuta"), Map.entry("sold", "Köpt"),
                    Map.entry("paid", "Betalt"), Map.entry("due", "Skuldsatt"), Map.entry("paidAhead", "Betalt i förväg"),
                    Map.entry("date", "Datum"), Map.entry("operation", "Händelse"), Map.entry("description", "Beskrivning"),
                    Map.entry("amount", "Belopp"), Map.entry("balance", "Saldo"), Map.entry("sale", "Försäljning"),
                    Map.entry("payment", "Betalning"), Map.entry("noLines", "Inga rader"),
                    Map.entry("status", "Status"), Map.entry("active", "Aktivt"), Map.entry("closed", "Stängt"),
                    Map.entry("dates", "Period"), Map.entry("money", "Pengar"), Map.entry("moneyIn", "Pengar in"),
                    Map.entry("moneyOut", "Pengar ut"), Map.entry("cashProfit", "Kontantvinst"),
                    Map.entry("sales", "Försäljning"), Map.entry("salesTotal", "Försäljning"), Map.entry("owed", "Kvar att få"),
                    Map.entry("salesProfit", "Vinst inklusive fordringar"), Map.entry("stockProfit", "Vinst på det sålda"),
                    Map.entry("costOfSold", "Kostnad för sålt"), Map.entry("runningCosts", "Driftkostnader"),
                    Map.entry("stock", "Lager"), Map.entry("item", "Artikel"), Map.entry("bought", "Köpt"),
                    Map.entry("soldUnits", "Sålt"), Map.entry("left", "Kvar"), Map.entry("averageCost", "Snittkostnad"),
                    Map.entry("profit", "Vinst"), Map.entry("stockValue", "Lagervärde"), Map.entry("clients", "Kunder"),
                    Map.entry("partners", "Delägare"), Map.entry("partner", "Delägare"), Map.entry("share", "Andel"),
                    Map.entry("capital", "Kapital"), Map.entry("profitShare", "Del av vinsten"),
                    Map.entry("received", "Fått"), Map.entry("partnerDue", "Kvar att få"),
                    Map.entry("budget", "Budget"), Map.entry("spent", "Använt"), Map.entry("notes", "Anteckningar"),
                    Map.entry("noMoney", "Inga pengar har rörts än"),
                    Map.entry("cashRule", "Kontantvinst = pengar in − pengar ut; makulerade rader räknas inte"),
                    Map.entry("clientRule", "Skuldsatt = köpt − betalt, per valuta")));

    private static final Map<String, Map<String, String>> UNITS = Map.of(
            "ar", Map.of("PIECE", "قطعة", "HOUR", "ساعة", "DAY", "يوم", "TRIP", "نقلة", "KG", "كغ", "TON", "طن",
                    "LITER", "لتر", "METER", "متر", "SQUARE_METER", "م²"),
            "en", Map.of("PIECE", "pcs", "HOUR", "h", "DAY", "days", "TRIP", "trips", "KG", "kg", "TON", "t",
                    "LITER", "l", "METER", "m", "SQUARE_METER", "m²"),
            "sv", Map.of("PIECE", "st", "HOUR", "tim", "DAY", "dagar", "TRIP", "körningar", "KG", "kg", "TON", "ton",
                    "LITER", "l", "METER", "m", "SQUARE_METER", "m²"));

    // the short word of a unit (PIECE, HOUR...) in the language; "" when unknown
    public static String unit(String lang, String unit) {
        Map<String, String> words = UNITS.getOrDefault(PartnerStatementTexts.language(lang), UNITS.get("ar"));
        return unit == null ? "" : words.getOrDefault(unit, "");
    }

    public static Map<String, String> of(String lang) {
        return TEXTS.getOrDefault(lang == null ? "ar" : lang.toLowerCase(), TEXTS.get("ar"));
    }
}
