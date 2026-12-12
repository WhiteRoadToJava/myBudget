package com.mybudget.server.services.project;

import java.util.Map;

// The words of the "Receipts" pages (ar, en, sv); Arabic when unknown.
public final class ReceiptTexts {

    private ReceiptTexts() {
    }

    private static final Map<String, Map<String, String>> TEXTS = Map.of(
            "ar", Map.of("receipts", "الإيصالات", "income", "دخل", "expense", "مصروف", "transfer", "تحويل",
                    "partner", "الشريك", "noPreview", "لا يمكن عرض هذه الصورة في PDF (صيغة WebP أو HEIC، أو الملف غير موجود)",
                    "more", "و{n} إيصالاً آخر لم تُعرض هنا لكي لا يكبر الملف"),
            "en", Map.of("receipts", "Receipts", "income", "Income", "expense", "Expense", "transfer", "Transfer",
                    "partner", "Partner", "noPreview", "This photo can not be shown in a PDF (WebP or HEIC, or the file is missing)",
                    "more", "and {n} more receipts, left out to keep the file small"),
            "sv", Map.of("receipts", "Kvitton", "income", "Inkomst", "expense", "Utgift", "transfer", "Överföring",
                    "partner", "Delägare", "noPreview", "Bilden kan inte visas i en PDF (WebP eller HEIC, eller så saknas filen)",
                    "more", "och {n} kvitton till, utelämnade för att hålla filen liten"));

    public static Map<String, String> of(String lang) {
        return TEXTS.getOrDefault(lang == null ? "ar" : lang.toLowerCase(), TEXTS.get("ar"));
    }
}