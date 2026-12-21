package com.banking.account.infrastructure.web;

import com.banking.account.application.result.AccountStatementItem;
import com.banking.account.application.result.AccountStatementReport;
import com.banking.account.application.usecase.GenerateReportUseCase;
import com.banking.account.domain.exception.InvalidValueObjectException;
import com.banking.account.domain.model.AccountType;
import com.banking.account.infrastructure.logging.CorrelationIdFilter;
import com.banking.account.infrastructure.web.controller.ReportController;
import com.banking.account.infrastructure.web.error.GlobalExceptionHandler;
import com.banking.account.infrastructure.web.mapper.ReportWebMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReportController.class)
@Import({ReportWebMapper.class, GlobalExceptionHandler.class, CorrelationIdFilter.class})
class ReportControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private GenerateReportUseCase generateReportUseCase;

    @Test
    void validDateRangeReturnsReport() throws Exception {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 31);
        when(generateReportUseCase.generate(eq(1L), eq(start), eq(end))).thenReturn(report(start, end));

        mockMvc.perform(get("/reportes")
                        .param("fecha", "2026-01-01,2026-01-31")
                        .param("cliente", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.items[0].accountNumber").value("478758"));
    }

    @Test
    void malformedOrInvertedDatesReturnBadRequest() throws Exception {
        mockMvc.perform(get("/reportes").param("fecha", "not-a-date").param("cliente", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        when(generateReportUseCase.generate(
                eq(1L), eq(LocalDate.of(2026, 2, 1)), eq(LocalDate.of(2026, 1, 1))))
                .thenThrow(new InvalidValueObjectException("start date must not be after end date"));
        mockMvc.perform(get("/reportes")
                        .param("fecha", "2026-02-01,2026-01-01")
                        .param("cliente", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private static AccountStatementReport report(LocalDate start, LocalDate end) {
        return new AccountStatementReport(1L, "Taylor Reed", start, end, List.of(
                new AccountStatementItem(start, "Taylor Reed", "478758", AccountType.AHORROS,
                        new BigDecimal("100.00"), true, new BigDecimal("25.00"), new BigDecimal("125.00"))));
    }
}
