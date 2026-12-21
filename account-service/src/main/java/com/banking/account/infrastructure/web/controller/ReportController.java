package com.banking.account.infrastructure.web.controller;

import com.banking.account.application.usecase.GenerateReportUseCase;
import com.banking.account.infrastructure.web.dto.AccountStatementReportResponse;
import com.banking.account.infrastructure.web.mapper.ReportWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/reportes")
@Tag(name = "Reports", description = "Customer account statement reports")
public class ReportController {

    private final GenerateReportUseCase generateReportUseCase;
    private final ReportWebMapper mapper;

    public ReportController(GenerateReportUseCase generateReportUseCase, ReportWebMapper mapper) {
        this.generateReportUseCase = generateReportUseCase;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(summary = "Generate an account statement",
            description = "Returns a customer statement for an inclusive ISO-8601 date range.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Report generated"),
            @ApiResponse(responseCode = "400", description = "Date range is malformed or invalid"),
            @ApiResponse(responseCode = "404", description = "Customer reference not found")
    })
    public AccountStatementReportResponse generate(
            @Parameter(name = "fecha", in = ParameterIn.QUERY, required = true,
                    description = "Inclusive ISO-8601 start and end dates separated by a comma")
            @RequestParam("fecha") String dateRange,
            @Parameter(name = "cliente", in = ParameterIn.QUERY, required = true,
                    description = "Customer identifier")
            @RequestParam("cliente") Long customerId) {
        String[] dates = dateRange.split(",", -1);
        if (dates.length != 2 || dates[0].isBlank() || dates[1].isBlank()) {
            throw new IllegalArgumentException("fecha must contain two comma-separated ISO-8601 dates");
        }
        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = LocalDate.parse(dates[0]);
            endDate = LocalDate.parse(dates[1]);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("fecha must contain valid ISO-8601 dates", exception);
        }
        return mapper.toResponse(generateReportUseCase.generate(customerId, startDate, endDate));
    }
}
