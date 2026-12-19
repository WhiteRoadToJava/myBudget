package com.mybudget.server.services.project;

import com.mybudget.server.exeptions.DuplicateNameException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NameRulesTest {

    @Test
    void differentNamesPass() {
        assertDoesNotThrow(() -> NameRules.requireUnique(List.of("Ali", "Omar", "علي", "عمر")));
    }

    @Test
    void caseAndSpacesDoNotMakeANewName() {
        DuplicateNameException e = assertThrows(DuplicateNameException.class,
                () -> NameRules.requireUnique(List.of("Ali Hassan", "Omar", "  ali   hassan ")));
        assertEquals("ali   hassan", e.getName());
    }

    @Test
    void hamzaDiacriticsAndTaMarbutaDoNotMakeANewName() {
        assertThrows(DuplicateNameException.class, () -> NameRules.requireUnique(List.of("أحمد", "احمد")));
        assertThrows(DuplicateNameException.class, () -> NameRules.requireUnique(List.of("عَلي", "علي")));
        assertThrows(DuplicateNameException.class, () -> NameRules.requireUnique(List.of("فاطمة", "فاطمه")));
        assertThrows(DuplicateNameException.class, () -> NameRules.requireUnique(List.of("مصطفى", "مصطفي")));
    }

    @Test
    void anEmptyListPasses() {
        assertDoesNotThrow(() -> NameRules.requireUnique(List.of()));
    }
}
