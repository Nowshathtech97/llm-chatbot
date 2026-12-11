
package com.nowshath.llm.chatbot.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.service.AnalyticsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/analytics")
@Tag(
    name = "Analytics",
    description = "Personal and Business dashboard figures for the authenticated user"
)
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    @Operation(
        summary = "Dashboard overview",
        description = "Income, expenses, savings / net cash flow, month-over-month "
                + "comparison, monthly series, category breakdown and recent "
                + "transactions for the authenticated user, all computed from "
                + "their own persisted transactions in a single currency."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Overview computed."),
        @ApiResponse(responseCode = "400", description = "Invalid currency or period."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public AnalyticsOverviewResponse overview(

            @Parameter(description = "ISO 4217 currency code (defaults to the profile currency)")
            @RequestParam(required = false) String currency,

            @Parameter(description = "Inclusive start date (yyyy-MM-dd)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,

            @Parameter(description = "Inclusive end date (yyyy-MM-dd)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,

            @Parameter(description = "Recent transactions to return (1-20, default 5)")
            @RequestParam(required = false) Integer recentLimit,

            Authentication authentication) {

        return analyticsService.overview(
                authentication.getName(),
                currency,
                startDate,
                endDate,
                recentLimit
        );
    }
}
