package com.banking.account.infrastructure.web;

import com.banking.account.application.command.CreateAccountCommand;
import com.banking.account.application.command.PatchAccountCommand;
import com.banking.account.application.command.UpdateAccountCommand;
import com.banking.account.application.exception.AccountNotFoundException;
import com.banking.account.application.exception.DuplicateAccountNumberException;
import com.banking.account.application.port.out.PageResult;
import com.banking.account.application.usecase.CreateAccountUseCase;
import com.banking.account.application.usecase.GetAccountUseCase;
import com.banking.account.application.usecase.UpdateAccountUseCase;
import com.banking.account.domain.model.Account;
import com.banking.account.domain.model.AccountNumber;
import com.banking.account.domain.model.AccountType;
import com.banking.account.domain.model.Money;
import com.banking.account.infrastructure.logging.CorrelationIdFilter;
import com.banking.account.infrastructure.web.controller.AccountController;
import com.banking.account.infrastructure.web.error.GlobalExceptionHandler;
import com.banking.account.infrastructure.web.mapper.AccountWebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import({AccountWebMapper.class, GlobalExceptionHandler.class, CorrelationIdFilter.class})
class AccountControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private CreateAccountUseCase createAccountUseCase;
    @MockitoBean private GetAccountUseCase getAccountUseCase;
    @MockitoBean private UpdateAccountUseCase updateAccountUseCase;

    @Test
    void createsAccountWithLocation() throws Exception {
        when(createAccountUseCase.create(any(CreateAccountCommand.class))).thenReturn(account());

        mockMvc.perform(post("/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber":"478758","accountType":"AHORROS","initialBalance":100.00,"customerId":7}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/cuentas/10"))
                .andExpect(jsonPath("$.currentBalance").value(100.00));
    }

    @Test
    void getsAndListsAccounts() throws Exception {
        when(getAccountUseCase.getById(10L)).thenReturn(account());
        when(getAccountUseCase.list(0, 20)).thenReturn(new PageResult<>(List.of(account()), 0, 20, 1, 1));

        mockMvc.perform(get("/cuentas/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));
        mockMvc.perform(get("/cuentas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accountNumber").value("478758"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void updatesAndPatchesAccount() throws Exception {
        when(updateAccountUseCase.update(any(UpdateAccountCommand.class))).thenReturn(account());
        when(updateAccountUseCase.patch(any(PatchAccountCommand.class))).thenReturn(account());

        mockMvc.perform(put("/cuentas/10").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountType":"CORRIENTE","status":true}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(request(HttpMethod.PATCH, "/cuentas/10").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":false}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void emptyPatchIsBadRequest() throws Exception {
        mockMvc.perform(request(HttpMethod.PATCH, "/cuentas/10")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void duplicateAndMissingAccountReturnProblemDetails() throws Exception {
        when(createAccountUseCase.create(any(CreateAccountCommand.class)))
                .thenThrow(new DuplicateAccountNumberException("478758"));
        when(getAccountUseCase.getById(99L)).thenThrow(new AccountNotFoundException(99L));

        mockMvc.perform(post("/cuentas").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber":"478758","accountType":"AHORROS","initialBalance":100,"customerId":7}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        mockMvc.perform(get("/cuentas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void doesNotExposeDeleteEndpoint() throws Exception {
        mockMvc.perform(delete("/cuentas/1")).andExpect(status().isMethodNotAllowed());
    }

    private static Account account() {
        return Account.reconstitute(10L, new AccountNumber("478758"), AccountType.AHORROS,
                Money.of("100"), Money.of("100"), true, 7L);
    }
}
