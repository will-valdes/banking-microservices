package com.banking.account.infrastructure.web.controller;

import com.banking.account.application.port.out.PageResult;
import com.banking.account.application.usecase.GetMovementUseCase;
import com.banking.account.application.usecase.RegisterMovementUseCase;
import com.banking.account.application.usecase.UpdateMovementUseCase;
import com.banking.account.domain.model.Movement;
import com.banking.account.infrastructure.web.dto.MovementResponse;
import com.banking.account.infrastructure.web.dto.PageResponse;
import com.banking.account.infrastructure.web.dto.RegisterMovementRequest;
import com.banking.account.infrastructure.web.dto.UpdateMovementRequest;
import com.banking.account.infrastructure.web.mapper.MovementWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/movimientos")
@Tag(name = "Movements", description = "Account movement operations")
public class MovementController {

    private final RegisterMovementUseCase registerMovementUseCase;
    private final GetMovementUseCase getMovementUseCase;
    private final UpdateMovementUseCase updateMovementUseCase;
    private final MovementWebMapper mapper;

    public MovementController(
            RegisterMovementUseCase registerMovementUseCase,
            GetMovementUseCase getMovementUseCase,
            UpdateMovementUseCase updateMovementUseCase,
            MovementWebMapper mapper) {
        this.registerMovementUseCase = registerMovementUseCase;
        this.getMovementUseCase = getMovementUseCase;
        this.updateMovementUseCase = updateMovementUseCase;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Register an account movement",
            description = "Registers a deposit or withdrawal. The optional Idempotency-Key header makes retries safe.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Movement registered"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "404", description = "Account or customer reference not found"),
            @ApiResponse(responseCode = "422", description = "Insufficient balance")
    })
    public ResponseEntity<MovementResponse> register(
            @Valid @RequestBody RegisterMovementRequest request,
            @Parameter(name = "Idempotency-Key", in = ParameterIn.HEADER, required = false,
                    description = "Optional key used to safely retry this request")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        Movement created = registerMovementUseCase.register(mapper.toCommand(request, idempotencyKey));
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/movimientos/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(created));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a movement by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movement found"),
            @ApiResponse(responseCode = "404", description = "Movement not found")
    })
    public MovementResponse getById(@PathVariable Long id) {
        return mapper.toResponse(getMovementUseCase.getById(id));
    }

    @GetMapping
    @Operation(summary = "List movements", description = "Returns movements using bounded pagination.")
    @ApiResponse(responseCode = "200", description = "Movement page returned")
    public PageResponse<MovementResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<Movement> result = getMovementUseCase.list(page, size);
        return mapper.toResponse(result);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Correct a movement", description = "Only the latest movement of an account may be corrected.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movement corrected"),
            @ApiResponse(responseCode = "404", description = "Movement not found"),
            @ApiResponse(responseCode = "409", description = "Historical movement cannot be edited")
    })
    public MovementResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMovementRequest request) {
        return mapper.toResponse(updateMovementUseCase.update(mapper.toCommand(id, request)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Correct the amount of a movement",
            description = "Only the latest movement of an account may be corrected.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Movement corrected"),
            @ApiResponse(responseCode = "404", description = "Movement not found"),
            @ApiResponse(responseCode = "409", description = "Historical movement cannot be edited")
    })
    public MovementResponse patch(
            @PathVariable Long id,
            @Valid @RequestBody UpdateMovementRequest request) {
        return mapper.toResponse(updateMovementUseCase.update(mapper.toCommand(id, request)));
    }
}
