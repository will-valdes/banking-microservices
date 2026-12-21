package com.banking.account.infrastructure.persistence.adapter;

import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.Money;
import com.banking.account.infrastructure.persistence.entity.AccountEntity;
import org.springframework.stereotype.Component;

@Component
public class AccountPersistenceMapper {

    public AccountEntity toEntity(Account account) {
        return new AccountEntity(
                account.id(),
                account.accountNumber().value(),
                account.accountType(),
                account.initialBalance().amount(),
                account.currentBalance().amount(),
                account.status(),
                account.customerId());
    }

    public Account toDomain(AccountEntity entity) {
        return Account.reconstitute(
                entity.getId(),
                new AccountNumber(entity.getAccountNumber()),
                entity.getAccountType(),
                Money.of(entity.getInitialBalance()),
                Money.of(entity.getCurrentBalance()),
                entity.isStatus(),
                entity.getCustomerId());
    }
}
