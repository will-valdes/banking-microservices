package com.banking.customer.infrastructure.web.controller;

import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.application.usecase.CreateCustomerUseCase;
import com.banking.customer.application.usecase.DeactivateCustomerUseCase;
import com.banking.customer.application.usecase.GetCustomerUseCase;
import com.banking.customer.application.usecase.UpdateCustomerUseCase;
import com.banking.customer.domain.model.Customer;
import com.banking.customer.infrastructure.web.dto.CreateCustomerRequest;
import com.banking.customer.infrastructure.web.dto.CustomerResponse;
import com.banking.customer.infrastructure.web.dto.PageResponse;
import com.banking.customer.infrastructure.web.dto.PatchCustomerRequest;
import com.banking.customer.infrastructure.web.dto.UpdateCustomerRequest;
import com.banking.customer.infrastructure.web.mapper.CustomerWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/clientes")
@Tag(name = "Customers", description = "Customer management operations")
public class CustomerController {

    private final CreateCustomerUseCase createCustomerUseCase;
    private final GetCustomerUseCase getCustomerUseCase;
    private final UpdateCustomerUseCase updateCustomerUseCase;
    private final DeactivateCustomerUseCase deactivateCustomerUseCase;
    private final CustomerWebMapper mapper;

    public CustomerController(
            CreateCustomerUseCase createCustomerUseCase,
            GetCustomerUseCase getCustomerUseCase,
            UpdateCustomerUseCase updateCustomerUseCase,
            DeactivateCustomerUseCase deactivateCustomerUseCase,
            CustomerWebMapper mapper) {
        this.createCustomerUseCase = createCustomerUseCase;
        this.getCustomerUseCase = getCustomerUseCase;
        this.updateCustomerUseCase = updateCustomerUseCase;
        this.deactivateCustomerUseCase = deactivateCustomerUseCase;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Create a customer", description = "Registers a customer and returns its public representation.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Customer created"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "409", description = "Identification is already in use")
    })
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        Customer created = createCustomerUseCase.create(mapper.toCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/clientes/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer found"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public CustomerResponse getById(@PathVariable Long id) {
        return mapper.toResponse(getCustomerUseCase.getById(id));
    }

    @GetMapping
    @Operation(summary = "List customers", description = "Lists customers using bounded pagination.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer page returned"),
            @ApiResponse(responseCode = "400", description = "Pagination parameters are invalid")
    })
    public PageResponse<CustomerResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<Customer> result = getCustomerUseCase.list(page, size);
        return mapper.toResponse(result);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a customer", description = "Replaces the customer's profile and contact information.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer updated"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public CustomerResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        return mapper.toResponse(updateCustomerUseCase.update(mapper.toCommand(id, request)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update customer contact information")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contact information updated"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public CustomerResponse patch(
            @PathVariable Long id,
            @Valid @RequestBody PatchCustomerRequest request) {
        return mapper.toResponse(updateCustomerUseCase.patch(mapper.toCommand(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a customer", description = "Soft-deactivates a customer without deleting its record.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Customer deactivated"),
            @ApiResponse(responseCode = "404", description = "Customer not found")
    })
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        deactivateCustomerUseCase.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
