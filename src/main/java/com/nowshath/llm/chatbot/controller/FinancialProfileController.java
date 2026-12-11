
package com.nowshath.llm.chatbot.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.FinancialProfileRequest;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.service.FinancialProfileService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@RestController
@RequestMapping("/api/financial-profile")
@Tag(
    name = "Financial Profile",
    description = "Personal / Business account type and currency preferences "
            + "for the authenticated user"
)
public class FinancialProfileController {

    private final FinancialProfileService financialProfileService;

    public FinancialProfileController(
            FinancialProfileService financialProfileService) {
        this.financialProfileService = financialProfileService;
    }

    @GetMapping
    @Operation(
        summary = "Get the authenticated user's financial profile",
        description = "Returns the account type and preferences. When the "
                + "user has not onboarded yet, onboarded is false."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Profile retrieved."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public FinancialProfileResponse getProfile(
            Authentication authentication) {

        String userId = authentication.getName();

        return financialProfileService.getProfile(userId);
    }

    @PutMapping
    @Operation(
        summary = "Create or update the financial profile",
        description = "Onboarding and profile edits. Creates the profile on "
                + "first call, otherwise updates it. Ownership is enforced "
                + "from the JWT."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Profile saved."),
        @ApiResponse(responseCode = "400", description = "Invalid profile data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<FinancialProfileResponse> saveProfile(
            @Valid @RequestBody FinancialProfileRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        FinancialProfileResponse response =
                financialProfileService.saveProfile(userId, request);

        return ResponseEntity.ok(response);
    }
}
