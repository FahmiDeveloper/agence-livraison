package com.colisflow.controller;

import com.colisflow.dto.OperationsDtos.*;
import com.colisflow.repository.AuditLogRepository;
import com.colisflow.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OperationsController {

    private final PickupService pickupService;
    private final ReconciliationService reconciliationService;
    private final InvoiceService invoiceService;
    private final DashboardService dashboardService;
    private final AuditLogRepository auditLogRepository;
    private final AuthService authService;

    // --- Pick-up Requests ---
    @GetMapping("/pickups")
    public List<PickupResponse> listPickups() {
        return pickupService.listPickups(authService.getCurrentUser());
    }

    @PostMapping("/pickups")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN')")
    public ResponseEntity<PickupResponse> createPickup(@RequestBody CreatePickupRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pickupService.createPickup(req, authService.getCurrentUser()));
    }

    @PatchMapping("/pickups/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public PickupResponse assignPickup(@PathVariable Long id, @Valid @RequestBody AssignPickupRequest req) {
        return pickupService.assignCourier(id, req, authService.getCurrentUser());
    }

    @PatchMapping("/pickups/{id}/collected")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'LIVREUR')")
    public PickupResponse collectPickup(@PathVariable Long id) {
        return pickupService.markCollected(id, authService.getCurrentUser());
    }

    @PatchMapping("/pickups/{id}/cancel")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'AGENT')")
    public PickupResponse cancelPickup(@PathVariable Long id) {
        return pickupService.cancelPickup(id, authService.getCurrentUser());
    }

    // --- Cash Reconciliation ---
    @GetMapping("/reconciliations/summaries")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<CourierCashSummary> courierCashSummaries() {
        return reconciliationService.getCourierCashSummaries();
    }

    @GetMapping("/reconciliations/my-wallet")
    @PreAuthorize("hasRole('LIVREUR')")
    public CourierCashSummary myWallet() {
        return reconciliationService.getCourierWallet(authService.getCurrentUser());
    }

    @GetMapping("/reconciliations")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'LIVREUR')")
    public List<ReconciliationResponse> listReconciliations() {
        return reconciliationService.listReconciliations(authService.getCurrentUser());
    }

    @PostMapping("/reconciliations")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<ReconciliationResponse> createReconciliation(@Valid @RequestBody CreateReconciliationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reconciliationService.createReconciliation(req, authService.getCurrentUser()));
    }

    // --- Invoices & Payouts ---
    @GetMapping("/invoices/balances")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<ClientBalanceSummary> clientBalances() {
        return invoiceService.getClientBalances();
    }

    @GetMapping("/invoices/my-balance")
    @PreAuthorize("hasRole('CLIENT')")
    public ClientBalanceSummary myBalance() {
        return invoiceService.getBalanceForClient(authService.getCurrentUser().getId());
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CLIENT')")
    public List<InvoiceResponse> listInvoices() {
        return invoiceService.listInvoices(authService.getCurrentUser());
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CLIENT')")
    public InvoiceResponse getInvoice(@PathVariable Long id) {
        return invoiceService.getInvoice(id, authService.getCurrentUser());
    }

    @GetMapping("/invoices/{id}/pdf")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CLIENT')")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        InvoiceResponse inv = invoiceService.getInvoice(id, authService.getCurrentUser());
        byte[] pdf = invoiceService.downloadInvoicePdf(id, authService.getCurrentUser());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + inv.invoiceNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<InvoiceResponse> generateInvoice(@Valid @RequestBody GenerateInvoiceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(invoiceService.generateInvoice(req, authService.getCurrentUser()));
    }

    @PatchMapping("/invoices/{id}/pay")
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceResponse markPaid(@PathVariable Long id, @RequestBody(required = false) MarkInvoicePaidRequest req) {
        return invoiceService.markInvoicePaid(id, req, authService.getCurrentUser());
    }

    // --- Dashboards ---
    @GetMapping("/dashboard/admin")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public AdminDashboardStats adminDashboard() {
        return dashboardService.getAdminStats();
    }

    @GetMapping("/dashboard/client")
    @PreAuthorize("hasRole('CLIENT')")
    public ClientDashboardStats clientDashboard() {
        return dashboardService.getClientStats(authService.getCurrentUser());
    }

    // --- Audit Logs ---
    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuditLogResponse> auditLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(a -> new AuditLogResponse(a.getId(), a.getActorEmail(), a.getActorRole(),
                        a.getAction(), a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt()))
                .toList();
    }
}
