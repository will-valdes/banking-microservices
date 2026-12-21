package com.banking.account.application.usecase;

import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.result.AccountStatementItem;
import com.banking.account.application.result.AccountStatementReport;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.DateRange;
import com.banking.account.domain.model.Movement;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

public final class GenerateReportUseCase {

    private final AccountRepositoryPort accountRepository;
    private final MovementRepositoryPort movementRepository;
    private final CustomerRefRepositoryPort customerRefRepository;

    public GenerateReportUseCase(
            AccountRepositoryPort accountRepository,
            MovementRepositoryPort movementRepository,
            CustomerRefRepositoryPort customerRefRepository) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
        this.customerRefRepository = customerRefRepository;
    }

    public AccountStatementReport generate(Long customerId, LocalDate startDate, LocalDate endDate) {
        DateRange dateRange = new DateRange(startDate, endDate);
        CustomerRef customerRef = customerRefRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new CustomerRefNotFoundException(customerId));
        List<AccountStatementItem> items = accountRepository.findByCustomerId(customerId).stream()
                .flatMap(account -> movementRepository
                        .findByAccountIdAndDateRange(account.id(), dateRange).stream()
                        .map(movement -> toItem(customerRef, account, movement)))
                .toList();
        return new AccountStatementReport(
                customerId, customerRef.name(), startDate, endDate, items);
    }

    private static AccountStatementItem toItem(
            CustomerRef customerRef, Account account, Movement movement) {
        return new AccountStatementItem(
                movement.date().atZone(ZoneOffset.UTC).toLocalDate(),
                customerRef.name(),
                account.accountNumber().value(),
                account.accountType(),
                account.initialBalance().amount(),
                account.status(),
                movement.amount().amount(),
                movement.balance().amount());
    }
}
