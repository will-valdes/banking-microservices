package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DateRangeTest {

    @Test
    void acceptsOrderedAndSingleDayRanges() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        assertNotNull(new DateRange(start, LocalDate.of(2026, 12, 31)));
        assertNotNull(new DateRange(start, start));
    }

    @Test
    void rejectsNullDatesAndInvertedRanges() {
        LocalDate date = LocalDate.of(2026, 1, 1);
        assertThrows(InvalidValueObjectException.class, () -> new DateRange(null, date));
        assertThrows(InvalidValueObjectException.class, () -> new DateRange(date, null));
        assertThrows(InvalidValueObjectException.class,
                () -> new DateRange(date.plusDays(1), date));
    }

    @Test
    void rejectsRangesLongerThan366Days() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        assertThrows(InvalidValueObjectException.class,
                () -> new DateRange(start, start.plusDays(367)));
        assertNotNull(new DateRange(start, start.plusDays(366)));
    }

    @Test
    void containsBothInclusiveBoundaries() {
        LocalDate start = LocalDate.of(2026, 3, 10);
        LocalDate end = LocalDate.of(2026, 3, 12);
        DateRange range = new DateRange(start, end);

        assertTrue(range.contains(start));
        assertTrue(range.contains(start.plusDays(1)));
        assertTrue(range.contains(end));
        assertFalse(range.contains(start.minusDays(1)));
        assertFalse(range.contains(end.plusDays(1)));
        assertFalse(range.contains(null));
    }
}
