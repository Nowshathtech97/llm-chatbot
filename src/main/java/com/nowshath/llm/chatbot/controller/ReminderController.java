package com.nowshath.llm.chatbot.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.ReminderResponse;
import com.nowshath.llm.chatbot.dto.ReminderSummaryResponse;
import com.nowshath.llm.chatbot.entity.ReminderStatus;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.dto.ReminderPreferences;
import com.nowshath.llm.chatbot.service.ReminderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * In-app financial reminders for the authenticated user. The owning user always
 * comes from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/reminders")
@Tag(
    name = "Reminders",
    description = "In-app financial reminders across all modules"
)
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping
    @Operation(
        summary = "List the user's reminders",
        description = "Optionally filter to only PENDING, COMPLETED or "
                + "DISMISSED reminders."
    )
    public List<ReminderResponse> list(
            @RequestParam(required = false) ReminderStatus status,
            @RequestParam(required = false) ReminderCategory category,
            @RequestParam(required = false) String due,
            Authentication authentication) {

        String userId = authentication.getName();

        return reminderService.list(userId, status, category, due);
    }

    @GetMapping("/preferences")
    public ReminderPreferences preferences(Authentication authentication) {
        return reminderService.preferences(authentication.getName());
    }

    @PutMapping("/preferences")
    public ReminderPreferences savePreferences(@RequestBody ReminderPreferences preferences,
            Authentication authentication) {
        return reminderService.savePreferences(authentication.getName(), preferences);
    }

    @GetMapping("/summary")
    @Operation(
        summary = "Reminder summary",
        description = "Pending total, overdue count and reminders due within "
                + "the next seven days."
    )
    public ReminderSummaryResponse summary(Authentication authentication) {
        return reminderService.summary(authentication.getName());
    }

    @PostMapping("/generate")
    @Operation(
        summary = "Generate reminders from the user's live data",
        description = "Scans the user's credit cards, loans, invoices, bills and "
                + "holdings and creates any missing reminders. De-duplicated, so "
                + "re-running never creates duplicates. Returns the reminders "
                + "created by this run."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Reminders generated."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public List<ReminderResponse> generate(Authentication authentication) {
        return reminderService.generate(authentication.getName());
    }

    @PatchMapping("/{reminderId}/complete")
    @Operation(summary = "Mark a reminder as completed")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Reminder completed."),
        @ApiResponse(responseCode = "404", description = "Reminder not found.")
    })
    public ReminderResponse complete(
            @PathVariable String reminderId,
            Authentication authentication) {

        return reminderService.complete(authentication.getName(), reminderId);
    }

    @PatchMapping("/{reminderId}/dismiss")
    @Operation(summary = "Dismiss a reminder")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Reminder dismissed."),
        @ApiResponse(responseCode = "404", description = "Reminder not found.")
    })
    public ReminderResponse dismiss(
            @PathVariable String reminderId,
            Authentication authentication) {

        return reminderService.dismiss(authentication.getName(), reminderId);
    }

    @PatchMapping("/{reminderId}/read")
    @Operation(summary = "Mark a reminder as read")
    public ReminderResponse markRead(@PathVariable String reminderId, Authentication authentication) {
        return reminderService.markRead(authentication.getName(), reminderId);
    }

    @DeleteMapping("/{reminderId}")
    @Operation(summary = "Delete a reminder")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Reminder deleted."),
        @ApiResponse(responseCode = "404", description = "Reminder not found.")
    })
    public ResponseEntity<Void> delete(
            @PathVariable String reminderId,
            Authentication authentication) {

        reminderService.delete(authentication.getName(), reminderId);

        return ResponseEntity.noContent().build();
    }
}
