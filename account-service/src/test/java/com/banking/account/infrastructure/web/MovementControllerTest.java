package com.banking.account.infrastructure.web;

import com.banking.account.application.command.RegisterMovementCommand;
import com.banking.account.application.command.UpdateMovementCommand;
import com.banking.account.application.usecase.GetMovementUseCase;
import com.banking.account.application.usecase.RegisterMovementUseCase;
import com.banking.account.application.usecase.UpdateMovementUseCase;
import com.banking.account.domain.exception.InsufficientBalanceException;
import com.banking.account.domain.exception.MovementNotEditableException;
import com.banking.account.domain.model.Money;
import com.banking.account.domain.model.Movement;
import com.banking.account.domain.model.MovementType;
import com.banking.account.infrastructure.logging.CorrelationIdFilter;
import com.banking.account.infrastructure.web.controller.MovementController;
import com.banking.account.infrastructure.web.error.GlobalExceptionHandler;
import com.banking.account.infrastructure.web.mapper.MovementWebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovementController.class)
@Import({MovementWebMapper.class, GlobalExceptionHandler.class, CorrelationIdFilter.class})
class MovementControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private RegisterMovementUseCase registerMovementUseCase;
    @MockitoBean private GetMovementUseCase getMovementUseCase;
    @MockitoBean private UpdateMovementUseCase updateMovementUseCase;

    @Test
    void createsMovementAndForwardsOptionalIdempotencyKey() throws Exception {
        when(registerMovementUseCase.register(any(RegisterMovementCommand.class))).thenReturn(movement());

        mockMvc.perform(post("/movimientos")
                        .header("Idempotency-Key", "request-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber":"478758","amount":25.00}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/movimientos/21"))
                .andExpect(jsonPath("$.balance").value(125.00));
        verify(registerMovementUseCase).register(argThat(command ->
                "request-123".equals(command.idempotencyKey())));
    }

    @Test
    void insufficientBalanceReturns422WithRequiredDetail() throws Exception {
        when(registerMovementUseCase.register(any(RegisterMovementCommand.class)))
                .thenThrow(new InsufficientBalanceException());

        mockMvc.perform(post("/movimientos").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber":"478758","amount":-500.00}
                                """))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Saldo no disponible"));
    }

    @Test
    void editingHistoricalMovementReturnsConflictProblem() throws Exception {
        when(updateMovementUseCase.update(any(UpdateMovementCommand.class)))
                .thenThrow(new MovementNotEditableException());

        mockMvc.perform(put("/movimientos/21").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":-10.00}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void patchDelegatesToMovementUpdateAndDeleteIsNotAllowed() throws Exception {
        when(updateMovementUseCase.update(any(UpdateMovementCommand.class))).thenReturn(movement());

        mockMvc.perform(request(HttpMethod.PATCH, "/movimientos/21").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":-10.00}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/movimientos/1")).andExpect(status().isMethodNotAllowed());
    }

    private static Movement movement() {
        return Movement.reconstitute(21L, 10L, Instant.parse("2026-03-01T10:00:00Z"),
                MovementType.DEPOSIT, Money.of("25"), Money.of("125"));
    }
}
