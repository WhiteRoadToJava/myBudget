package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.MessageRequest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageRulesTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    private static MessageRequest request(String text, String kind, String about, LocalDate date, String paymentId) {
        MessageRequest r = new MessageRequest();
        r.setText(text);
        r.setKind(kind);
        r.setAboutType(about);
        r.setAboutDate(date);
        r.setAboutPaymentId(paymentId);
        return r;
    }

    @Test
    void aMessageIsTrimmedAndNotEmptyOrTooLong() {
        MessageRules.Checked c = MessageRules.check(request("  hello ", null, "DAY", TODAY, null), true, TODAY);
        assertEquals("hello", c.text());
        assertEquals("MESSAGE", c.kind());
        // a plain message carries no "about"
        assertNull(c.aboutType());
        assertThrows(IllegalArgumentException.class, () -> MessageRules.check(request("   ", null, null, null, null), true, TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x".repeat(1001), null, null, null, null), true, TODAY));
    }

    @Test
    void anObjectionIsAboutAPastDayOrAPayment() {
        MessageRules.Checked day = MessageRules.check(request("I was there", "objection", "day", TODAY, null), true, TODAY);
        assertEquals("OBJECTION", day.kind());
        assertEquals("DAY", day.aboutType());
        assertEquals(TODAY, day.aboutDate());
        MessageRules.Checked pay = MessageRules.check(request("Not 500", "OBJECTION", "PAYMENT", null, " e1 "), true, TODAY);
        assertEquals("e1", pay.aboutPaymentId());
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x", "OBJECTION", "DAY", TODAY.plusDays(1), null), true, TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x", "OBJECTION", "PAYMENT", null, ""), true, TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x", "OBJECTION", null, null, null), true, TODAY));
    }

    @Test
    void onlyTheWorkerObjects() {
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x", "OBJECTION", "DAY", TODAY, null), false, TODAY));
        assertThrows(IllegalArgumentException.class,
                () -> MessageRules.check(request("x", "SPAM", null, null, null), true, TODAY));
    }
}