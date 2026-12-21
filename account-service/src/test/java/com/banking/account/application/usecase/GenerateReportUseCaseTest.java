package com.banking.account.application.usecase;

import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.application.port.out.MovementRepositoryPort;
import com.banking.account.application.result.AccountStatementReport;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.AccountType;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.DateRange;
import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;
import com.banking.account.domain.model.MovementType;
import com.banking.account.domain.exception.InvalidValueObjectException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateReportUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    @Mock private AccountRepositoryPort accountRepository;
    @Mock private CustomerRefRepositoryPort customerRefRepository;
    @Mock private MovementRepositoryPort movementRepository;

    @Test
    void generatesReportRowsFromMovementsInDateRange() {
        Account account = Account.create(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100"), 7L, customer());
        Movement movement = Movement.reconstitute(11L, 10L, NOW, MovementType.DEPOSIT,
                Money.of("25"), Money.of("125"));
        LocalDate start = LocalDate.of(2026, 3, 1);
        LocalDate end = LocalDate.of(2026, 3, 2);
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(customer()));
        when(accountRepository.findByCustomerId(7L)).thenReturn(List.of(account));
        when(movementRepository.findByAccountIdAndDateRange(10L, new DateRange(start, end)))
                .thenReturn(List.of(movement));

        AccountStatementReport report = useCase().generate(7L, start, end);

        assertEquals(7L, report.customerId());
        assertEquals("Taylor Reed", report.customerName());
        assertEquals(start, report.startDate());
        assertEquals(end, report.endDate());
        assertEquals(1, report.items().size());
        assertEquals(LocalDate.of(2026, 3, 1), report.items().get(0).date());
        assertEquals("478758", report.items().get(0).accountNumber());
        assertEquals(Money.of("25"), Money.of(report.items().get(0).movementAmount()));
        assertEquals(Money.of("125"), Money.of(report.items().get(0).availableBalance()));
        verify(movementRepository).findByAccountIdAndDateRange(10L, new DateRange(start, end));
    }

    @Test
    void rejectsInvertedDateRange() {
        assertThrows(InvalidValueObjectException.class,
                () -> useCase().generate(7L, LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 1)));
    }

    @Test
    void rejectsMissingCustomerReference() {
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.empty());
        assertThrows(CustomerRefNotFoundException.class,
                () -> useCase().generate(7L, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2)));
    }

    private GenerateReportUseCase useCase() {
        return new GenerateReportUseCase(accountRepository, movementRepository, customerRefRepository);
    }

    private static CustomerRef customer() {
        return new CustomerRef(7L, "Taylor Reed", true, 1, "e1", NOW);
    }
}
