package com.banking.customer.infrastructure.web.mapper;

import com.banking.customer.application.command.CreateCustomerCommand;
import com.banking.customer.application.command.PatchCustomerCommand;
import com.banking.customer.application.command.UpdateCustomerCommand;
import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.domain.model.Customer;
import com.banking.customer.infrastructure.web.dto.CreateCustomerRequest;
import com.banking.customer.infrastructure.web.dto.CustomerResponse;
import com.banking.customer.infrastructure.web.dto.PageResponse;
import com.banking.customer.infrastructure.web.dto.PatchCustomerRequest;
import com.banking.customer.infrastructure.web.dto.UpdateCustomerRequest;
import org.springframework.stereotype.Component;

@Component
public class CustomerWebMapper {

    public CreateCustomerCommand toCommand(CreateCustomerRequest request) {
        return new CreateCustomerCommand(
                request.name(),
                request.gender(),
                request.age(),
                request.identification(),
                request.address(),
                request.phone(),
                request.password());
    }

    public UpdateCustomerCommand toCommand(Long id, UpdateCustomerRequest request) {
        return new UpdateCustomerCommand(
                id,
                request.name(),
                request.gender(),
                request.age(),
                request.address(),
                request.phone());
    }

    public PatchCustomerCommand toCommand(Long id, PatchCustomerRequest request) {
        return new PatchCustomerCommand(id, request.address(), request.phone());
    }

    public CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.id(),
                customer.name(),
                customer.gender(),
                customer.age(),
                customer.identification(),
                customer.address(),
                customer.phone(),
                customer.status(),
                customer.version());
    }

    public PageResponse<CustomerResponse> toResponse(PageResult<Customer> page) {
        return new PageResponse<>(
                page.content().stream().map(this::toResponse).toList(),
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages());
    }
}
