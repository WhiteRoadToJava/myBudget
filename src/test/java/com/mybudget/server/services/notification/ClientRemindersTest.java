package com.mybudget.server.services.notification;

import com.mybudget.server.dto.project.ClientAmount;
import com.mybudget.server.modules.enums.NotificationType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ClientRemindersTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    @Test
    void remindsTheDayBeforeAndTheDayAfter() {
        assertEquals(Optional.of(NotificationType.CLIENT_PAYMENT_DUE), ClientReminders.typeFor(TODAY.plusDays(1), TODAY));
        assertEquals(Optional.of(NotificationType.CLIENT_PAYMENT_LATE), ClientReminders.typeFor(TODAY.minusDays(1), TODAY));
        assertTrue(ClientReminders.typeFor(TODAY, TODAY).isEmpty());
        assertTrue(ClientReminders.typeFor(TODAY.plusDays(2), TODAY).isEmpty());
        assertTrue(ClientReminders.typeFor(null, TODAY).isEmpty());
    }

    @Test
    void writesOnlyWhatIsStillOwed() {
        assertEquals("1200 USD + 300.5 SEK", ClientReminders.owed(List.of(
                new ClientAmount("USD", 1500, 300, 1200),
                new ClientAmount("SEK", 300.5, 0, 300.5),
                new ClientAmount("EUR", 100, 100, 0),
                new ClientAmount("TRY", 50, 80, -30))));
        assertEquals("", ClientReminders.owed(List.of(new ClientAmount("SEK", 10, 10, 0))));
        assertEquals("", ClientReminders.owed(null));
    }

    @Test
    void thePhoneTextNamesTheClientAndTheProject() {
        String text = NotificationTexts.render(NotificationType.CLIENT_PAYMENT_DUE,
                Map.of("name", "Ali", "project", "Digger", "amount", "1200 USD"), "en").body();
        assertEquals("Tomorrow Ali (Digger) should pay: 1200 USD. Send a reminder?", text);
        assertTrue(NotificationTexts.render(NotificationType.CLIENT_PAYMENT_LATE,
                Map.of("name", "علي", "project", "الحفار", "amount", "50 USD"), "ar").body().contains("علي"));
    }
}
