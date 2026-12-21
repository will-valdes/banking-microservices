package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountNumberTest {

    @Test
    void acceptsNumericAndAlphanumericValuesAndTrimsWhitespace() {
        assertEquals("478758", new AccountNumber(" 478758 ").value());
        assertEquals("ACC-12A", new AccountNumber(" ACC-12A ").value());
    }

    @Test
    void rejectsNullAndBlankValues() {
        assertThrows(InvalidValueObjectException.class, () -> new AccountNumber(null));
        assertThrows(InvalidValueObjectException.class, () -> new AccountNumber(""));
        assertThrows(InvalidValueObjectException.class, () -> new AccountNumber("  \t "));
    }

    @Test
    void rejectsValuesLongerThanThirtyCharacters() {
        assertThrows(InvalidValueObjectException.class,
                () -> new AccountNumber("A".repeat(31)));
        assertEquals("A".repeat(30), new AccountNumber("A".repeat(30)).value());
    }
}
