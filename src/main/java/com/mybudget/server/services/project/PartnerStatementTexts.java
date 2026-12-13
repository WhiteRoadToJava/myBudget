package com.mybudget.server.services.project;

import java.util.Map;

// The words of the partner statement in the user's language (ar, en, sv); Arabic when unknown
public final class PartnerStatementTexts {

    private PartnerStatementTexts() {
    }

    private static final Map<String, Map<String, String>> TEXTS = Map.of(
            "ar", Map.ofEntries(
                    Map.entry("title", "كشف شريك"),
                    Map.entry("printed", "طُبع بتاريخ"),
                    Map.entry("project", "المشروع"),
                    Map.entry("partner", "الشريك"),
                    Map.entry("share", "حصته من الربح"),
                    Map.entry("currency", "العملة"),
                    Map.entry("capitalTotal", "رأس المال"),
                    Map.entry("profitShare", "حصته من الربح"),
                    Map.entry("receivedTotal", "استلم"),
                    Map.entry("due", "الباقي له"),
                    Map.entry("overpaid", "استلم أكثر من حصته"),
                    Map.entry("date", "التاريخ"),
                    Map.entry("operation", "العملية"),
                    Map.entry("description", "البيان"),
                    Map.entry("amount", "المبلغ"),
                    Map.entry("capital", "وضع رأس مال"),
                    Map.entry("costPaid", "دفع تكلفة"),
                    Map.entry("received", "استلم"),
                    Map.entry("incomeTaken", "أخذ دخلاً"),
                    Map.entry("settlementPaid", "دفع لشريك"),
                    Map.entry("settlementReceived", "استلم من شريك"),
                    Map.entry("noTransactions", "لا توجد حركات"),
                    Map.entry("rule", "الباقي له = رأس المال + حصته من الربح − ما استلم")),
            "en", Map.ofEntries(
                    Map.entry("title", "Partner statement"),
                    Map.entry("printed", "Printed"),
                    Map.entry("project", "Project"),
                    Map.entry("partner", "Partner"),
                    Map.entry("share", "Share of the profit"),
                    Map.entry("currency", "Currency"),
                    Map.entry("capitalTotal", "Capital"),
                    Map.entry("profitShare", "Part of the profit"),
                    Map.entry("receivedTotal", "Received"),
                    Map.entry("due", "Still due"),
                    Map.entry("overpaid", "Got more than his part"),
                    Map.entry("date", "Date"),
                    Map.entry("operation", "Operation"),
                    Map.entry("description", "Description"),
                    Map.entry("amount", "Amount"),
                    Map.entry("capital", "Put in capital"),
                    Map.entry("costPaid", "Paid a cost"),
                    Map.entry("received", "Received"),
                    Map.entry("incomeTaken", "Took income"),
                    Map.entry("settlementPaid", "Paid a partner"),
                    Map.entry("settlementReceived", "Received from a partner"),
                    Map.entry("noTransactions", "No transactions"),
                    Map.entry("rule", "Still due = capital + part of the profit − received")),
            "sv", Map.ofEntries(
                    Map.entry("title", "Delägarutdrag"),
                    Map.entry("printed", "Utskrivet"),
                    Map.entry("project", "Projekt"),
                    Map.entry("partner", "Delägare"),
                    Map.entry("share", "Andel av vinsten"),
                    Map.entry("currency", "Valuta"),
                    Map.entry("capitalTotal", "Kapital"),
                    Map.entry("profitShare", "Del av vinsten"),
                    Map.entry("receivedTotal", "Fått"),
                    Map.entry("due", "Kvar att få"),
                    Map.entry("overpaid", "Fått mer än sin del"),
                    Map.entry("date", "Datum"),
                    Map.entry("operation", "Händelse"),
                    Map.entry("description", "Beskrivning"),
                    Map.entry("amount", "Belopp"),
                    Map.entry("capital", "Satte in kapital"),
                    Map.entry("costPaid", "Betalade en kostnad"),
                    Map.entry("received", "Fick"),
                    Map.entry("incomeTaken", "Tog en inkomst"),
                    Map.entry("settlementPaid", "Betalade en delägare"),
                    Map.entry("settlementReceived", "Fick från en delägare"),
                    Map.entry("noTransactions", "Inga transaktioner"),
                    Map.entry("rule", "Kvar att få = kapital + del av vinsten − fått")));

    public static Map<String, String> of(String lang) {
        return TEXTS.getOrDefault(lang == null ? "ar" : lang.toLowerCase(), TEXTS.get("ar"));
    }

    public static boolean isRtl(String lang) {
        return lang == null || "ar".equalsIgnoreCase(lang) || !TEXTS.containsKey(lang.toLowerCase());
    }

    public static String language(String lang) {
        return lang == null || !TEXTS.containsKey(lang.toLowerCase()) ? "ar" : lang.toLowerCase();
    }
}