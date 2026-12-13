
package com.nowshath.llm.chatbot.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.BusinessCustomerRequest;
import com.nowshath.llm.chatbot.dto.BusinessCustomerResponse;
import com.nowshath.llm.chatbot.dto.InvoicePaymentRequest;
import com.nowshath.llm.chatbot.dto.InvoicePaymentResponse;
import com.nowshath.llm.chatbot.dto.InvoiceRequest;
import com.nowshath.llm.chatbot.dto.InvoiceResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.service.BusinessInvoiceService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;
import com.nowshath.llm.chatbot.entity.AccountType;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Business sales and receivables for the authenticated user. The owning user
 * always comes from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/business")
@Tag(
    name = "Business — Sales & Receivables",
    description = "Customers, sales invoices, receipts and the receivables "
            + "dashboard"
)
public class BusinessInvoiceController {

    private final BusinessInvoiceService businessInvoiceService;
    private final FinancialProfileService profileService;

    public BusinessInvoiceController(
            BusinessInvoiceService businessInvoiceService,
            FinancialProfileService profileService) {
        this.businessInvoiceService = businessInvoiceService;
        this.profileService = profileService;
    }

    /** Enforces the account type for every route in this controller. */
    @ModelAttribute
    public void requireBusinessProfile(Authentication authentication) {
        if (authentication != null
                && profileService.getProfile(authentication.getName()).getAccountType()
                        != AccountType.BUSINESS) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Business account required");
        }
    }

    // ------------------------------------------------------------------
    // Customers
    // ------------------------------------------------------------------

    @GetMapping("/customers")
    @Operation(summary = "List the user's business customers")
    public List<BusinessCustomerResponse> listCustomers(
            Authentication authentication) {

        return businessInvoiceService.listCustomers(authentication.getName());
    }

    @PostMapping("/customers")
    @Operation(summary = "Add a business customer")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Customer created."),
        @ApiResponse(responseCode = "400", description = "Invalid customer data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<BusinessCustomerResponse> createCustomer(
            @Valid @RequestBody BusinessCustomerRequest request,
            Authentication authentication) {

        BusinessCustomerResponse created = businessInvoiceService.createCustomer(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/customers/{customerId}")
    @Operation(summary = "Get one business customer")
    public BusinessCustomerResponse getCustomer(
            @PathVariable String customerId,
            Authentication authentication) {

        return businessInvoiceService.getCustomer(
                authentication.getName(), customerId);
    }

    @PutMapping("/customers/{customerId}")
    @Operation(summary = "Update a business customer")
    public BusinessCustomerResponse updateCustomer(
            @PathVariable String customerId,
            @Valid @RequestBody BusinessCustomerRequest request,
            Authentication authentication) {

        return businessInvoiceService.updateCustomer(
                authentication.getName(), customerId, request);
    }

    @DeleteMapping("/customers/{customerId}")
    @Operation(summary = "Delete a business customer")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Customer deleted."),
        @ApiResponse(responseCode = "404", description = "Customer not found.")
    })
    public ResponseEntity<Void> deleteCustomer(
            @PathVariable String customerId,
            Authentication authentication) {

        businessInvoiceService.deleteCustomer(
                authentication.getName(), customerId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Invoices
    // ------------------------------------------------------------------

    @GetMapping("/invoices")
    @Operation(summary = "List the user's sales invoices")
    public List<InvoiceResponse> listInvoices(Authentication authentication) {
        return businessInvoiceService.listInvoices(authentication.getName());
    }

    @PostMapping("/invoices")
    @Operation(
        summary = "Create a draft sales invoice",
        description = "Totals are recomputed from the lines. The invoice starts "
                + "as a DRAFT and creates no revenue until it is issued."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Invoice created."),
        @ApiResponse(responseCode = "400", description = "Invalid invoice data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody InvoiceRequest request,
            Authentication authentication) {

        InvoiceResponse created = businessInvoiceService.createInvoice(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/invoices/{invoiceId}")
    @Operation(summary = "Get one sales invoice")
    public InvoiceResponse getInvoice(
            @PathVariable String invoiceId,
            Authentication authentication) {

        return businessInvoiceService.getInvoice(
                authentication.getName(), invoiceId);
    }

    @PutMapping("/invoices/{invoiceId}")
    @Operation(
        summary = "Update a draft sales invoice",
        description = "Only a DRAFT invoice may be edited; its lines are fully "
                + "replaced and the totals recomputed."
    )
    public InvoiceResponse updateInvoice(
            @PathVariable String invoiceId,
            @Valid @RequestBody InvoiceRequest request,
            Authentication authentication) {

        return businessInvoiceService.updateInvoice(
                authentication.getName(), invoiceId, request);
    }

    @DeleteMapping("/invoices/{invoiceId}")
    @Operation(summary = "Delete a sales invoice and its receipts")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Invoice deleted."),
        @ApiResponse(responseCode = "404", description = "Invoice not found.")
    })
    public ResponseEntity<Void> deleteInvoice(
            @PathVariable String invoiceId,
            Authentication authentication) {

        businessInvoiceService.deleteInvoice(
                authentication.getName(), invoiceId);

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/invoices/{invoiceId}/issue")
    @Operation(
        summary = "Issue a draft invoice",
        description = "Recognises revenue once by creating a single income "
                + "ledger row for the invoice total."
    )
    public InvoiceResponse issueInvoice(
            @PathVariable String invoiceId,
            Authentication authentication) {

        return businessInvoiceService.issueInvoice(
                authentication.getName(), invoiceId);
    }

    @PostMapping("/invoices/{invoiceId}/cancel")
    @Operation(
        summary = "Cancel an invoice",
        description = "Removes the revenue row an issued invoice created."
    )
    public InvoiceResponse cancelInvoice(
            @PathVariable String invoiceId,
            Authentication authentication) {

        return businessInvoiceService.cancelInvoice(
                authentication.getName(), invoiceId);
    }

    // ------------------------------------------------------------------
    // Invoice payments
    // ------------------------------------------------------------------

    @GetMapping("/invoices/{invoiceId}/payments")
    @Operation(summary = "List the receipts recorded against an invoice")
    public List<InvoicePaymentResponse> listPayments(
            @PathVariable String invoiceId,
            Authentication authentication) {

        return businessInvoiceService.listPayments(
                authentication.getName(), invoiceId);
    }

    @PostMapping("/invoices/{invoiceId}/payments")
    @Operation(
        summary = "Record a receipt against an invoice",
        description = "Settlement of an already-recognised receivable; it "
                + "increases the amount paid and never creates income."
    )
    public ResponseEntity<InvoicePaymentResponse> addPayment(
            @PathVariable String invoiceId,
            @Valid @RequestBody InvoicePaymentRequest request,
            Authentication authentication) {

        InvoicePaymentResponse created = businessInvoiceService.addPayment(
                authentication.getName(), invoiceId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/invoices/{invoiceId}/payments/{paymentId}")
    @Operation(summary = "Delete a receipt and rebuild the invoice balance")
    public ResponseEntity<Void> deletePayment(
            @PathVariable String invoiceId,
            @PathVariable String paymentId,
            Authentication authentication) {

        businessInvoiceService.deletePayment(
                authentication.getName(), invoiceId, paymentId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    @GetMapping("/receivables")
    @Operation(
        summary = "Receivables dashboard",
        description = "Revenue earned, cash collected and the outstanding "
                + "receivable, with the overdue and upcoming invoices."
    )
    public ReceivablesOverviewResponse receivables(Authentication authentication) {
        return businessInvoiceService.receivablesOverview(authentication.getName());
    }
}
