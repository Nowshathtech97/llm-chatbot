
package com.nowshath.llm.chatbot.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.DashboardOverviewResponse;
import com.nowshath.llm.chatbot.service.DashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/dashboard")
@Tag(
    name = "Dashboard",
    description = "Consolidated personal and business dashboard for the authenticated user"
)
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    @Operation(
        summary = "Consolidated dashboard overview",
        description = "Current-month cash flow, credit cards, loans, investments, "
                + "business receivables / payables and reminders for the "
                + "authenticated user, all in a single currency and computed from "
                + "their own persisted data."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Overview computed."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public DashboardOverviewResponse overview(Authentication authentication) {

        return dashboardService.overview(authentication.getName());
    }
}
