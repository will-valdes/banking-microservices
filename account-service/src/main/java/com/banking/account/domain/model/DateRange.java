package com.banking.account.domain.model;

import com.banking.account.domain.exception.InvalidValueObjectException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record DateRange(LocalDate startDate, LocalDate endDate) {

    private static final long MAX_SPAN_DAYS = 366;

    public DateRange {
        if (startDate == null) {
            throw new InvalidValueObjectException("start date must not be null");
        }
        if (endDate == null) {
            throw new InvalidValueObjectException("end date must not be null");
        }
        if (startDate.isAfter(endDate)) {
            throw new InvalidValueObjectException("start date must not be after end date");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) > MAX_SPAN_DAYS) {
            throw new InvalidValueObjectException("date range must not exceed 366 days");
        }
    }

    public boolean contains(LocalDate date) {
        return date != null && !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
