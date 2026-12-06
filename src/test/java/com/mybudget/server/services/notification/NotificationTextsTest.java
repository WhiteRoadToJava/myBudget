package com.mybudget.server.services.notification;

import com.mybudget.server.modules.enums.NotificationType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class NotificationTextsTest {

    @Test
    void aScheduleInEachLanguage() {
        Map<String, String> p = Map.of("name", "Rent", "kind", "EXPENSE", "amount", "500", "currency", "USD");
        assertEquals("نُفّذ الجدول «Rent»: مصروف 500 USD", NotificationTexts.render(NotificationType.SCHEDULE_DONE, p, "ar").body());
        assertEquals("Schedule “Rent” ran: expense 500 USD", NotificationTexts.render(NotificationType.SCHEDULE_DONE, p, "en").body());
        assertEquals("Schemat ”Rent” kördes: utgift 500 USD", NotificationTexts.render(NotificationType.SCHEDULE_DONE, p, "sv").body());
        assertEquals("MyBudget", NotificationTexts.render(NotificationType.SCHEDULE_DONE, p, "ar").title());
    }

    @Test
    void theDaysLeftWithTheLanguagesPlural() {
        Map<String, String> p = Map.of("days", "3", "endsAt", "2026-12-10");
        assertEquals("تبقى 3 أيام على نهاية اشتراكك (10 ديسمبر).",
                NotificationTexts.render(NotificationType.SUBSCRIPTION_ENDING, p, "ar").body());
        assertEquals("يبقى يوم واحد", NotificationTexts.days("1", "ar"));
        assertEquals("Your subscription ends in 1 day (10 December).",
                NotificationTexts.render(NotificationType.SUBSCRIPTION_ENDING, Map.of("days", "1", "endsAt", "2026-12-10"), "en").body());
    }

    @Test
    void arabicWhenTheLanguageIsUnknownAndNoPlaceholdersLeft() {
        assertEquals("ar", NotificationTexts.languageOf(null));
        assertEquals("sv", NotificationTexts.languageOf("sv-SE"));
        for (NotificationType type : NotificationType.values()) {
            for (String lang : new String[]{"ar", "en", "sv"}) {
                String body = NotificationTexts.render(type, Map.of("name", "X", "days", "7", "endsAt", "2026-12-10",
                        "minutes", "15", "amount", "1", "currency", "SEK", "kind", "INCOMSE"), lang).body();
                assertFalse(body.contains("{"), type + " " + lang + ": " + body);
            }
        }
    }
}
