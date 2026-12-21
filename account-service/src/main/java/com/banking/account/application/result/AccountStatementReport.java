package com.banking.account.application.result;

import java.time.LocalDate;
import java.util.List;

public record AccountStatementReport(
        Long customerId,
        String customerName,
        LocalDate startDate,
        LocalDate endDate,
        List<AccountStatementItem> items) {

    public AccountStatementReport {
        items = List.copyOf(items);
    }
}
