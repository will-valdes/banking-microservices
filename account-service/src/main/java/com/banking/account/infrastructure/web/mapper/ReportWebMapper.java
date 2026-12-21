package com.banking.account.infrastructure.web.mapper;

import com.banking.account.application.result.AccountStatementItem;
import com.banking.account.application.result.AccountStatementReport;
import com.banking.account.infrastructure.web.dto.AccountStatementItemResponse;
import com.banking.account.infrastructure.web.dto.AccountStatementReportResponse;
import org.springframework.stereotype.Component;

@Component
public class ReportWebMapper {

    public AccountStatementReportResponse toResponse(AccountStatementReport report) {
        return new AccountStatementReportResponse(
                report.customerId(),
                report.customerName(),
                report.startDate(),
                report.endDate(),
                report.items().stream().map(this::toResponse).toList());
    }

    private AccountStatementItemResponse toResponse(AccountStatementItem item) {
        return new AccountStatementItemResponse(
                item.date(),
                item.customerName(),
                item.accountNumber(),
                item.accountType(),
                item.initialBalance(),
                item.accountStatus(),
                item.movementAmount(),
                item.availableBalance());
    }
}
