package com.banking.customer.infrastructure.web;

import com.banking.customer.application.command.CreateCustomerCommand;
import com.banking.customer.application.command.PatchCustomerCommand;
import com.banking.customer.application.command.UpdateCustomerCommand;
import com.banking.customer.application.exception.CustomerNotFoundException;
import com.banking.customer.application.exception.DuplicateIdentificationException;
import com.banking.customer.application.port.out.PageResult;
import com.banking.customer.application.usecase.CreateCustomerUseCase;
import com.banking.customer.application.usecase.DeactivateCustomerUseCase;
import com.banking.customer.application.usecase.GetCustomerUseCase;
import com.banking.customer.application.usecase.UpdateCustomerUseCase;
import com.banking.customer.domain.model.Customer;
import com.banking.customer.domain.model.Gender;
import com.banking.customer.infrastructure.logging.CorrelationIdFilter;
import com.banking.customer.infrastructure.web.controller.CustomerController;
import com.banking.customer.infrastructure.web.error.GlobalExceptionHandler;
import com.banking.customer.infrastructure.web.mapper.CustomerWebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import({CustomerWebMapper.class, GlobalExceptionHandler.class, CorrelationIdFilter.class})
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateCustomerUseCase createCustomerUseCase;

    @MockitoBean
    private GetCustomerUseCase getCustomerUseCase;

    @MockitoBean
    private UpdateCustomerUseCase updateCustomerUseCase;

    @MockitoBean
    private DeactivateCustomerUseCase deactivateCustomerUseCase;

    @Test
    void postCreatesCustomerWithoutReturningPassword() throws Exception {
        Customer customer = activeCustomer();
        when(createCustomerUseCase.create(any(CreateCustomerCommand.class))).thenReturn(customer);

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taylor Reed",
                                  "gender": "F",
                                  "age": 30,
                                  "identification": "ID-42",
                                  "address": "10 Oak Road",
                                  "phone": "555-0142",
                                  "password": "secret"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/clientes/42"))
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.name").value("Taylor Reed"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void postWithInvalidPayloadReturnsProblemDetail() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","gender":"F","age":-1,"identification":"","address":"","phone":"","password":"x"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    void postWithDuplicateIdentificationReturnsConflictProblemDetail() throws Exception {
        when(createCustomerUseCase.create(any(CreateCustomerCommand.class)))
                .thenThrow(new DuplicateIdentificationException("ID-42"));

        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getMissingCustomerReturnsNotFoundProblemDetail() throws Exception {
        when(getCustomerUseCase.getById(99L)).thenThrow(new CustomerNotFoundException(99L));

        mockMvc.perform(get("/clientes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void listReturnsPaginatedCustomerResponse() throws Exception {
        when(getCustomerUseCase.list(0, 20)).thenReturn(
                new PageResult<>(List.of(activeCustomer()), 0, 20, 1, 1));

        mockMvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(42))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
    }

    @Test
    void putUpdatesCustomer() throws Exception {
        when(updateCustomerUseCase.update(any(UpdateCustomerCommand.class))).thenReturn(activeCustomer());

        mockMvc.perform(put("/clientes/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Taylor Reed","gender":"F","age":30,"address":"10 Oak Road","phone":"555-0142"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void patchUpdatesContactInfo() throws Exception {
        when(updateCustomerUseCase.patch(any(PatchCustomerCommand.class))).thenReturn(activeCustomer());

        mockMvc.perform(patch("/clientes/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"address":"11 Oak Road"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42));
    }

    @Test
    void patchWithEmptyBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/clientes/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void deleteDeactivatesCustomer() throws Exception {
        when(deactivateCustomerUseCase.deactivate(42L)).thenReturn(activeCustomer());

        mockMvc.perform(delete("/clientes/42"))
                .andExpect(status().isNoContent());

        verify(deactivateCustomerUseCase).deactivate(42L);
    }

    @Test
    void propagatesCorrelationId() throws Exception {
        when(getCustomerUseCase.getById(42L)).thenReturn(activeCustomer());

        mockMvc.perform(get("/clientes/42").header("X-Correlation-Id", "trace-42"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "trace-42"));
    }

    private static String validCreateRequest() {
        return """
                {
                  "name": "Taylor Reed",
                  "gender": "F",
                  "age": 30,
                  "identification": "ID-42",
                  "address": "10 Oak Road",
                  "phone": "555-0142",
                  "password": "secret"
                }
                """;
    }

    private Customer activeCustomer() {
        return Customer.reconstitute(42L, "Taylor Reed", Gender.F, 30, "ID-42",
                "10 Oak Road", "555-0142", "password-hash-never-return", true, 1L);
    }
}
