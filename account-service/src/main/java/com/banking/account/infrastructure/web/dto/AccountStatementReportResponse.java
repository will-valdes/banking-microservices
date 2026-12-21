package com.banking.account.infrastructure.web.dto;

import java.time.LocalDate;
import java.util.List;

public record AccountStatementReportResponse(
        Long customerId,
        String customerName,
        LocalDate startDate,
        LocalDate endDate,
        List<AccountStatementItemResponse> items) {

    public AccountStatementReportResponse {
        items = List.copyOf(items);
    }
}
