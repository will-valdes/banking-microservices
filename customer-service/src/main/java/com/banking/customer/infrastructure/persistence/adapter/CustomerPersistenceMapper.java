package com.banking.customer.infrastructure.persistence.adapter;

import com.banking.customer.domain.model.Customer;
import com.banking.customer.infrastructure.persistence.entity.CustomerEntity;
import org.springframework.stereotype.Component;

@Component
public class CustomerPersistenceMapper {

    public CustomerEntity toEntity(Customer customer) {
        return new CustomerEntity(
                customer.id(),
                customer.name(),
                customer.gender(),
                customer.age(),
                customer.identification(),
                customer.address(),
                customer.phone(),
                customer.passwordHash(),
                customer.status(),
                customer.version());
    }

    public Customer toDomain(CustomerEntity entity) {
        return Customer.reconstitute(
                entity.getId(),
                entity.getName(),
                entity.getGender(),
                entity.getAge(),
                entity.getIdentification(),
                entity.getAddress(),
                entity.getPhone(),
                entity.getPassword(),
                entity.isStatus(),
                entity.getVersion());
    }
}
