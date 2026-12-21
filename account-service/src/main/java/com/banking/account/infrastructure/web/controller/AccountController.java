package com.banking.account.infrastructure.web.controller;

import com.banking.account.application.port.out.PageResult;
import com.banking.account.application.usecase.CreateAccountUseCase;
import com.banking.account.application.usecase.GetAccountUseCase;
import com.banking.account.application.usecase.UpdateAccountUseCase;
import com.banking.account.domain.model.Account;
import com.banking.account.infrastructure.web.dto.AccountResponse;
import com.banking.account.infrastructure.web.dto.CreateAccountRequest;
import com.banking.account.infrastructure.web.dto.PageResponse;
import com.banking.account.infrastructure.web.dto.PatchAccountRequest;
import com.banking.account.infrastructure.web.dto.UpdateAccountRequest;
import com.banking.account.infrastructure.web.mapper.AccountWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/cuentas")
@Tag(name = "Accounts", description = "Account management operations")
public class AccountController {

    private final CreateAccountUseCase createAccountUseCase;
    private final GetAccountUseCase getAccountUseCase;
    private final UpdateAccountUseCase updateAccountUseCase;
    private final AccountWebMapper mapper;

    public AccountController(
            CreateAccountUseCase createAccountUseCase,
            GetAccountUseCase getAccountUseCase,
            UpdateAccountUseCase updateAccountUseCase,
            AccountWebMapper mapper) {
        this.createAccountUseCase = createAccountUseCase;
        this.getAccountUseCase = getAccountUseCase;
        this.updateAccountUseCase = updateAccountUseCase;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Create an account")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Account created"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "404", description = "Customer reference not found"),
            @ApiResponse(responseCode = "409", description = "Account number already exists")
    })
    public ResponseEntity<AccountResponse> create(@Valid @RequestBody CreateAccountRequest request) {
        Account created = createAccountUseCase.create(mapper.toCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/cuentas/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an account by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account found"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse getById(@PathVariable Long id) {
        return mapper.toResponse(getAccountUseCase.getById(id));
    }

    @GetMapping
    @Operation(summary = "List accounts", description = "Returns accounts using bounded pagination.")
    @ApiResponse(responseCode = "200", description = "Account page returned")
    public PageResponse<AccountResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<Account> result = getAccountUseCase.list(page, size);
        return mapper.toResponse(result);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an account")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account updated"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAccountRequest request) {
        return mapper.toResponse(updateAccountUseCase.update(mapper.toCommand(id, request)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partially update an account")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Account updated"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "404", description = "Account not found")
    })
    public AccountResponse patch(
            @PathVariable Long id,
            @Valid @RequestBody PatchAccountRequest request) {
        return mapper.toResponse(updateAccountUseCase.patch(mapper.toCommand(id, request)));
    }
}
