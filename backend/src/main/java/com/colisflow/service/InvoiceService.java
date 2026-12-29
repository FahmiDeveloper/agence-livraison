package com.colisflow.service;

import com.colisflow.dto.OperationsDtos.*;
import com.colisflow.entity.Invoice;
import com.colisflow.entity.Parcel;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.InvoiceStatus;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.entity.enums.Role;
import com.colisflow.exception.ApiException;
import com.colisflow.repository.InvoiceRepository;
import com.colisflow.repository.ParcelRepository;
import com.colisflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final ParcelRepository parcelRepository;
    private final UserRepository userRepository;
    private final ParcelService parcelService;
    private final PdfService pdfService;
    private final AuditService auditService;

    public List<ClientBalanceSummary> getClientBalances() {
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.CLIENT).stream()
                .map(this::buildClientBalance)
                .toList();
    }

    public ClientBalanceSummary getBalanceForClient(Long clientId) {
        User client = userRepository.findById(clientId)
                .orElseThrow(() -> ApiException.notFound("Client introuvable"));
        return buildClientBalance(client);
    }

    private ClientBalanceSummary buildClientBalance(User client) {
        List<Parcel> uninvoiced = parcelRepository.findByClientIdAndStatusInAndInvoiceIsNull(
                client.getId(), List.of(ParcelStatus.LIVRE, ParcelStatus.RETOURNE_EXPEDITEUR));

        int deliveredCount = 0;
        int returnedCount = 0;
        BigDecimal codTotal = BigDecimal.ZERO;
        BigDecimal delFees = BigDecimal.ZERO;
        BigDecimal retFees = BigDecimal.ZERO;

        for (Parcel p : uninvoiced) {
            if (p.getStatus() == ParcelStatus.LIVRE) {
                deliveredCount++;
                codTotal = codTotal.add(p.getCodAmount());
                delFees = delFees.add(p.getDeliveryFee());
            } else {
                returnedCount++;
                retFees = retFees.add(p.getReturnFee());
            }
        }
        BigDecimal netPending = codTotal.subtract(delFees).subtract(retFees);

        BigDecimal alreadyPaid = invoiceRepository.findByClientIdOrderByCreatedAtDesc(client.getId()).stream()
                .filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .map(Invoice::getNetPayable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new ClientBalanceSummary(
                client.getId(), client.getFullName(), client.getCompanyName(),
                client.getRib(), client.getBankName(),
                deliveredCount, returnedCount, codTotal, delFees, retFees, netPending, alreadyPaid
        );
    }

    public List<InvoiceResponse> listInvoices(User currentUser) {
        List<Invoice> list = currentUser.getRole() == Role.CLIENT
                ? invoiceRepository.findByClientIdOrderByCreatedAtDesc(currentUser.getId())
                : invoiceRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().map(i -> toResponse(i, false)).toList();
    }

    public InvoiceResponse getInvoice(Long id, User currentUser) {
        Invoice inv = invoiceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Facture introuvable"));
        if (currentUser.getRole() == Role.CLIENT && !inv.getClient().getId().equals(currentUser.getId())) {
            throw ApiException.forbidden("Accès refusé");
        }
        return toResponse(inv, true);
    }

    public byte[] downloadInvoicePdf(Long id, User currentUser) {
        InvoiceResponse inv = getInvoice(id, currentUser);
        return pdfService.generateInvoicePdf(inv);
    }

    @Transactional
    public InvoiceResponse generateInvoice(GenerateInvoiceRequest req, User actor) {
        User client = userRepository.findById(req.clientId())
                .orElseThrow(() -> ApiException.notFound("Client introuvable"));

        List<Parcel> eligible = parcelRepository.findByClientIdAndStatusInAndInvoiceIsNull(
                client.getId(), List.of(ParcelStatus.LIVRE, ParcelStatus.RETOURNE_EXPEDITEUR));

        if (eligible.isEmpty()) {
            throw ApiException.badRequest("Aucun colis livré ou retourné non facturé pour ce client");
        }

        int deliveredCount = 0;
        int returnedCount = 0;
        BigDecimal totalCod = BigDecimal.ZERO;
        BigDecimal totalDelFees = BigDecimal.ZERO;
        BigDecimal totalRetFees = BigDecimal.ZERO;

        for (Parcel p : eligible) {
            if (p.getStatus() == ParcelStatus.LIVRE) {
                deliveredCount++;
                totalCod = totalCod.add(p.getCodAmount());
                totalDelFees = totalDelFees.add(p.getDeliveryFee());
            } else {
                returnedCount++;
                totalRetFees = totalRetFees.add(p.getReturnFee());
            }
        }

        BigDecimal net = totalCod.subtract(totalDelFees).subtract(totalRetFees);
        String number = "FAC-" + Year.now().getValue() + "-" + String.format("%04d", invoiceRepository.count() + 1);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(number)
                .client(client)
                .createdBy(actor)
                .periodStart(req.periodStart() != null ? req.periodStart() : LocalDate.now().minusDays(7))
                .periodEnd(req.periodEnd() != null ? req.periodEnd() : LocalDate.now())
                .totalDeliveredCount(deliveredCount)
                .totalReturnedCount(returnedCount)
                .totalCodCollected(totalCod)
                .totalDeliveryFees(totalDelFees)
                .totalReturnFees(totalRetFees)
                .netPayable(net)
                .status(InvoiceStatus.ISSUED)
                .notes(req.notes())
                .build();

        invoice = invoiceRepository.save(invoice);

        for (Parcel p : eligible) {
            p.setInvoice(invoice);
            parcelRepository.save(p);
        }

        auditService.log(actor, "INVOICE_GENERATED", "INVOICE", invoice.getInvoiceNumber(),
                "Facture générée pour " + client.getFullName() + " — Net: " + net + " DT");

        return toResponse(invoice, true);
    }

    @Transactional
    public InvoiceResponse markInvoicePaid(Long id, MarkInvoicePaidRequest req, User actor) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Facture introuvable"));
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw ApiException.badRequest("Cette facture est déjà marquée comme payée");
        }

        Instant now = Instant.now();
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(now);
        invoice.setPaymentReference(req != null && req.paymentReference() != null && !req.paymentReference().isBlank()
                ? req.paymentReference() : "VIR-" + invoice.getInvoiceNumber());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            invoice.setNotes(req.notes());
        }
        invoice = invoiceRepository.save(invoice);

        // Close delivered parcels as PAYE
        List<Parcel> parcels = parcelRepository.findByInvoiceIdOrderByCreatedAtAsc(invoice.getId());
        for (Parcel p : parcels) {
            if (p.getStatus() == ParcelStatus.LIVRE) {
                p.setStatus(ParcelStatus.PAYE);
                p.setPaidAt(now);
                parcelRepository.save(p);
                parcelService.recordHistory(p, ParcelStatus.LIVRE, ParcelStatus.PAYE, actor,
                        "Montant net reversé sur facture " + invoice.getInvoiceNumber() + " (Réf: " + invoice.getPaymentReference() + ")",
                        null, null, "Comptabilité ColisFlow");
            }
        }

        auditService.log(actor, "INVOICE_PAID", "INVOICE", invoice.getInvoiceNumber(),
                "Facture clôturée / virée (" + invoice.getNetPayable() + " DT) Réf: " + invoice.getPaymentReference());

        return toResponse(invoice, true);
    }

    private InvoiceResponse toResponse(Invoice inv, boolean includeItems) {
        List<InvoiceLineItem> items = new ArrayList<>();
        if (includeItems) {
            for (Parcel p : parcelRepository.findByInvoiceIdOrderByCreatedAtAsc(inv.getId())) {
                boolean isReturn = p.getStatus() == ParcelStatus.RETOURNE_EXPEDITEUR || p.getStatus() == ParcelStatus.RETOUR_EN_COURS;
                BigDecimal cod = isReturn ? BigDecimal.ZERO : p.getCodAmount();
                BigDecimal fee = isReturn ? p.getReturnFee() : p.getDeliveryFee();
                items.add(new InvoiceLineItem(
                        p.getTrackingCode(), p.getRecipientName(), p.getCityGovernorate(),
                        p.getStatus().getLabel(), cod, fee, cod.subtract(fee)
                ));
            }
        }
        return new InvoiceResponse(
                inv.getId(), inv.getInvoiceNumber(),
                inv.getClient().getId(), inv.getClient().getFullName(), inv.getClient().getCompanyName(),
                inv.getClient().getRib(), inv.getClient().getBankName(),
                inv.getCreatedBy().getFullName(),
                inv.getPeriodStart(), inv.getPeriodEnd(),
                inv.getTotalDeliveredCount(), inv.getTotalReturnedCount(),
                inv.getTotalCodCollected(), inv.getTotalDeliveryFees(), inv.getTotalReturnFees(),
                inv.getNetPayable(), inv.getStatus(), inv.getPaidAt(),
                inv.getPaymentReference(), inv.getNotes(), inv.getCreatedAt(), items
        );
    }
}
