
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

import com.nowshath.llm.chatbot.dto.BillPaymentRequest;
import com.nowshath.llm.chatbot.dto.BillPaymentResponse;
import com.nowshath.llm.chatbot.dto.BusinessBillRequest;
import com.nowshath.llm.chatbot.dto.BusinessBillResponse;
import com.nowshath.llm.chatbot.dto.BusinessSupplierRequest;
import com.nowshath.llm.chatbot.dto.BusinessSupplierResponse;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.service.BusinessBillService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;
import com.nowshath.llm.chatbot.entity.AccountType;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Business payables for the authenticated user. The owning user always comes
 * from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/business")
@Tag(
    name = "Business — Payables",
    description = "Suppliers, supplier bills, payments and the payables dashboard"
)
public class BusinessBillController {

    private final BusinessBillService businessBillService;
    private final FinancialProfileService profileService;

    public BusinessBillController(BusinessBillService businessBillService,
            FinancialProfileService profileService) {
        this.businessBillService = businessBillService;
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
    // Suppliers
    // ------------------------------------------------------------------

    @GetMapping("/suppliers")
    @Operation(summary = "List the user's business suppliers")
    public List<BusinessSupplierResponse> listSuppliers(
            Authentication authentication) {

        return businessBillService.listSuppliers(authentication.getName());
    }

    @PostMapping("/suppliers")
    @Operation(summary = "Add a business supplier")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Supplier created."),
        @ApiResponse(responseCode = "400", description = "Invalid supplier data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<BusinessSupplierResponse> createSupplier(
            @Valid @RequestBody BusinessSupplierRequest request,
            Authentication authentication) {

        BusinessSupplierResponse created = businessBillService.createSupplier(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/suppliers/{supplierId}")
    @Operation(summary = "Get one business supplier")
    public BusinessSupplierResponse getSupplier(
            @PathVariable String supplierId,
            Authentication authentication) {

        return businessBillService.getSupplier(
                authentication.getName(), supplierId);
    }

    @PutMapping("/suppliers/{supplierId}")
    @Operation(summary = "Update a business supplier")
    public BusinessSupplierResponse updateSupplier(
            @PathVariable String supplierId,
            @Valid @RequestBody BusinessSupplierRequest request,
            Authentication authentication) {

        return businessBillService.updateSupplier(
                authentication.getName(), supplierId, request);
    }

    @DeleteMapping("/suppliers/{supplierId}")
    @Operation(summary = "Delete a business supplier")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Supplier deleted."),
        @ApiResponse(responseCode = "404", description = "Supplier not found.")
    })
    public ResponseEntity<Void> deleteSupplier(
            @PathVariable String supplierId,
            Authentication authentication) {

        businessBillService.deleteSupplier(
                authentication.getName(), supplierId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Bills
    // ------------------------------------------------------------------

    @GetMapping("/bills")
    @Operation(summary = "List the user's supplier bills")
    public List<BusinessBillResponse> listBills(Authentication authentication) {
        return businessBillService.listBills(authentication.getName());
    }

    @PostMapping("/bills")
    @Operation(
        summary = "Create a supplier bill",
        description = "A bill creates no expense until it is paid; each payment "
                + "records the cost."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Bill created."),
        @ApiResponse(responseCode = "400", description = "Invalid bill data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<BusinessBillResponse> createBill(
            @Valid @RequestBody BusinessBillRequest request,
            Authentication authentication) {

        BusinessBillResponse created = businessBillService.createBill(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/bills/{billId}")
    @Operation(summary = "Get one supplier bill")
    public BusinessBillResponse getBill(
            @PathVariable String billId,
            Authentication authentication) {

        return businessBillService.getBill(authentication.getName(), billId);
    }

    @PutMapping("/bills/{billId}")
    @Operation(summary = "Update a supplier bill")
    public BusinessBillResponse updateBill(
            @PathVariable String billId,
            @Valid @RequestBody BusinessBillRequest request,
            Authentication authentication) {

        return businessBillService.updateBill(
                authentication.getName(), billId, request);
    }

    @DeleteMapping("/bills/{billId}")
    @Operation(summary = "Delete a supplier bill and its payments")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Bill deleted."),
        @ApiResponse(responseCode = "404", description = "Bill not found.")
    })
    public ResponseEntity<Void> deleteBill(
            @PathVariable String billId,
            Authentication authentication) {

        businessBillService.deleteBill(authentication.getName(), billId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Bill payments
    // ------------------------------------------------------------------

    @GetMapping("/bills/{billId}/payments")
    @Operation(summary = "List the payments recorded against a bill")
    public List<BillPaymentResponse> listPayments(
            @PathVariable String billId,
            Authentication authentication) {

        return businessBillService.listPayments(
                authentication.getName(), billId);
    }

    @PostMapping("/bills/{billId}/payments")
    @Operation(
        summary = "Record a payment against a bill",
        description = "Creates exactly one expense ledger row for the amount paid."
    )
    public ResponseEntity<BillPaymentResponse> addPayment(
            @PathVariable String billId,
            @Valid @RequestBody BillPaymentRequest request,
            Authentication authentication) {

        BillPaymentResponse created = businessBillService.addPayment(
                authentication.getName(), billId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/bills/{billId}/payments/{paymentId}")
    @Operation(
        summary = "Delete a bill payment",
        description = "Removes the expense row it created and rebuilds the "
                + "bill balance."
    )
    public ResponseEntity<Void> deletePayment(
            @PathVariable String billId,
            @PathVariable String paymentId,
            Authentication authentication) {

        businessBillService.deletePayment(
                authentication.getName(), billId, paymentId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Dashboard
    // ------------------------------------------------------------------

    @GetMapping("/payables")
    @Operation(
        summary = "Payables dashboard",
        description = "Total billed, total paid and the outstanding payable, "
                + "with the overdue and upcoming bills."
    )
    public PayablesOverviewResponse payables(Authentication authentication) {
        return businessBillService.payablesOverview(authentication.getName());
    }
}
