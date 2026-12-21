package com.banking.account.infrastructure.persistence.entity;

import com.banking.account.domain.model.AccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "account", schema = "account_schema")
public class AccountEntity {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "account_number", nullable = false, unique = true, length = 30)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 20)
    private AccountType accountType;

    @Column(name = "initial_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal initialBalance;

    @Column(name = "current_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal currentBalance;

    @Column(name = "status", nullable = false)
    private boolean status;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    protected AccountEntity() {
    }

    public AccountEntity(
            Long id,
            String accountNumber,
            AccountType accountType,
            BigDecimal initialBalance,
            BigDecimal currentBalance,
            boolean status,
            Long customerId) {
        this.id = id;
        this.accountNumber = accountNumber;
        this.accountType = accountType;
        this.initialBalance = initialBalance;
        this.currentBalance = currentBalance;
        this.status = status;
        this.customerId = customerId;
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public BigDecimal getCurrentBalance() {
        return currentBalance;
    }

    public boolean isStatus() {
        return status;
    }

    public Long getCustomerId() {
        return customerId;
    }
}
