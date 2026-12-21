package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.AccountType;
import com.banking.account.domain.model.Money;
import com.banking.account.infrastructure.persistence.entity.AccountEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AccountPersistenceMapperTest {

    private final AccountPersistenceMapper mapper = new AccountPersistenceMapper();

    @Test
    void mapsAccountToEntityAndBackThroughReconstitution() {
        Account account = Account.reconstitute(
                17L, new AccountNumber("  ACC-17 "), AccountType.CORRIENTE,
                Money.of("100.00"), Money.of("85.50"), false, 9L);

        AccountEntity entity = mapper.toEntity(account);
        Account restored = mapper.toDomain(entity);

        assertEquals(17L, restored.id());
        assertEquals(new AccountNumber("ACC-17"), restored.accountNumber());
        assertEquals(AccountType.CORRIENTE, restored.accountType());
        assertEquals(Money.of("100.00"), restored.initialBalance());
        assertEquals(Money.of("85.50"), restored.currentBalance());
        assertEquals(false, restored.status());
        assertEquals(9L, restored.customerId());
    }
}
