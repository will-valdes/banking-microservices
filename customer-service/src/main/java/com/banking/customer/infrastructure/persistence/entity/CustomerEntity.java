package com.banking.customer.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer", schema = "customer_schema")
@PrimaryKeyJoinColumn(name = "id")
public class CustomerEntity extends PersonEntity {

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "status", nullable = false)
    private boolean status;

    @Column(name = "version", nullable = false)
    private long version;

    protected CustomerEntity() {
    }

    public CustomerEntity(
            Long id,
            String name,
            com.banking.customer.domain.model.Gender gender,
            int age,
            String identification,
            String address,
            String phone,
            String password,
            boolean status,
            long version) {
        super(id, name, gender, age, identification, address, phone);
        this.password = password;
        this.status = status;
        this.version = version;
    }

    public String getPassword() {
        return password;
    }

    public boolean isStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }
}
