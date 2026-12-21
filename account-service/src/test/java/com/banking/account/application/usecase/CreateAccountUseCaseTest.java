package com.banking.account.application.usecase;

import com.banking.account.application.command.CreateAccountCommand;
import com.banking.account.application.exception.CustomerRefNotFoundException;
import com.banking.account.application.exception.DuplicateAccountNumberException;
import com.banking.account.application.port.out.AccountIdGeneratorPort;
import com.banking.account.application.port.out.AccountRepositoryPort;
import com.banking.account.application.port.out.CustomerRefRepositoryPort;
import com.banking.account.domain.exception.InactiveCustomerException;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.AccountType;
import com.banking.account.domain.model.CustomerRef;
import com.banking.account.domain.model.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateAccountUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");
    @Mock private AccountRepositoryPort accountRepository;
    @Mock private CustomerRefRepositoryPort customerRefRepository;
    @Mock private AccountIdGeneratorPort accountIdGenerator;

    @Test
    void createsAccountForActiveCustomer() {
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(activeCustomer()));
        when(accountRepository.existsByAccountNumber(new AccountNumber("478758"))).thenReturn(false);
        when(accountIdGenerator.nextId()).thenReturn(10L);
        when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreateAccountUseCase useCase = useCase();

        Account account = useCase.create(new CreateAccountCommand(
                "478758", AccountType.AHORROS, new BigDecimal("125.00"), 7L));

        assertEquals(10L, account.id());
        assertEquals(new AccountNumber("478758"), account.accountNumber());
        assertEquals(Money.of("125.00"), account.currentBalance());
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        assertEquals(7L, captor.getValue().customerId());
    }

    @Test
    void rejectsMissingCustomer() {
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.empty());

        assertThrows(CustomerRefNotFoundException.class, () -> useCase().create(command()));

        verify(accountRepository, never()).save(any());
    }

    @Test
    void rejectsInactiveCustomer() {
        when(customerRefRepository.findByCustomerId(7L))
                .thenReturn(Optional.of(new CustomerRef(7L, "Taylor Reed", false, 1, "e1", NOW)));

        assertThrows(InactiveCustomerException.class, () -> useCase().create(command()));

        verify(accountRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateAccountNumber() {
        when(customerRefRepository.findByCustomerId(7L)).thenReturn(Optional.of(activeCustomer()));
        when(accountRepository.existsByAccountNumber(new AccountNumber("478758"))).thenReturn(true);

        assertThrows(DuplicateAccountNumberException.class, () -> useCase().create(command()));

        verify(accountIdGenerator, never()).nextId();
        verify(accountRepository, never()).save(any());
    }

    private CreateAccountUseCase useCase() {
        return new CreateAccountUseCase(accountRepository, customerRefRepository, accountIdGenerator);
    }

    private static CreateAccountCommand command() {
        return new CreateAccountCommand("478758", AccountType.AHORROS, new BigDecimal("125.00"), 7L);
    }

    private static CustomerRef activeCustomer() {
        return new CustomerRef(7L, "Taylor Reed", true, 1, "e1", NOW);
    }
}
