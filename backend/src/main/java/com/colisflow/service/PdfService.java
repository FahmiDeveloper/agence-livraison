package com.colisflow.service;

import com.colisflow.dto.OperationsDtos.InvoiceLineItem;
import com.colisflow.dto.OperationsDtos.InvoiceResponse;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;

@Service
public class PdfService {

    @Value("${app.name:ColisFlow Express}")
    private String agencyName;

    @Value("${app.legal-address:Centre Urbain Nord, Tunis}")
    private String agencyAddress;

    @Value("${app.legal-phone:+216 71 000 000}")
    private String agencyPhone;

    @Value("${app.legal-email:contact@colisflow.tn}")
    private String agencyEmail;

    @Value("${app.tax-id:MF: 1234567/A/M/000}")
    private String agencyTaxId;

    @Value("${app.currency:DT}")
    private String currency;

    public byte[] generateInvoicePdf(InvoiceResponse invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Color primary = new Color(15, 23, 42);    // Slate 900
            Color accent = new Color(37, 99, 235);    // Cobalt Blue
            Color lightBg = new Color(241, 245, 249); // Slate 100
            Color muted = new Color(100, 116, 139);   // Slate 500
            Color emerald = new Color(5, 150, 105);

            Font fBrand = new Font(Font.HELVETICA, 20, Font.BOLD, primary);
            Font fTitle = new Font(Font.HELVETICA, 14, Font.BOLD, accent);
            Font fSub = new Font(Font.HELVETICA, 9, Font.NORMAL, muted);
            Font fLabel = new Font(Font.HELVETICA, 9, Font.BOLD, muted);
            Font fVal = new Font(Font.HELVETICA, 10, Font.NORMAL, primary);
            Font fValBold = new Font(Font.HELVETICA, 10, Font.BOLD, primary);
            Font fTh = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font fTd = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, primary);
            Font fTotal = new Font(Font.HELVETICA, 12, Font.BOLD, emerald);

            // Header Table
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{1.4f, 1f});

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph(agencyName, fBrand));
            leftHeader.addElement(new Paragraph(agencyAddress, fSub));
            leftHeader.addElement(new Paragraph("Tél: " + agencyPhone + " | " + agencyEmail, fSub));
            leftHeader.addElement(new Paragraph(agencyTaxId, fSub));
            header.addCell(leftHeader);

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph pTitle = new Paragraph("BORDEREAU DE PAIEMENT", fTitle);
            pTitle.setAlignment(Element.ALIGN_RIGHT);
            Paragraph pNum = new Paragraph("N° " + invoice.invoiceNumber(), fValBold);
            pNum.setAlignment(Element.ALIGN_RIGHT);
            Paragraph pPeriod = new Paragraph("Période : " + invoice.periodStart() + " au " + invoice.periodEnd(), fSub);
            pPeriod.setAlignment(Element.ALIGN_RIGHT);
            Paragraph pStatus = new Paragraph("Statut : " + (invoice.status().name().equals("PAID") ? "PAYÉE" : "ÉMISE"), fValBold);
            pStatus.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(pTitle);
            rightHeader.addElement(pNum);
            rightHeader.addElement(pPeriod);
            rightHeader.addElement(pStatus);
            header.addCell(rightHeader);

            doc.add(header);
            doc.add(new Paragraph(" "));

            // Client Card
            PdfPTable clientBox = new PdfPTable(2);
            clientBox.setWidthPercentage(100);
            clientBox.setSpacingAfter(14);
            PdfPCell c1 = new PdfPCell();
            c1.setBackgroundColor(lightBg);
            c1.setBorder(Rectangle.NO_BORDER);
            c1.setPadding(10);
            c1.addElement(new Paragraph("EXPÉDITEUR / CLIENT", fLabel));
            c1.addElement(new Paragraph(invoice.clientCompany() != null && !invoice.clientCompany().isBlank()
                    ? invoice.clientCompany() : invoice.clientName(), fValBold));
            c1.addElement(new Paragraph("Contact : " + invoice.clientName(), fVal));
            clientBox.addCell(c1);

            PdfPCell c2 = new PdfPCell();
            c2.setBackgroundColor(lightBg);
            c2.setBorder(Rectangle.NO_BORDER);
            c2.setPadding(10);
            c2.addElement(new Paragraph("COORDONNÉES BANCAIRES (RIB)", fLabel));
            c2.addElement(new Paragraph(invoice.clientBankName() != null ? invoice.clientBankName() : "Non renseignée", fValBold));
            c2.addElement(new Paragraph(invoice.clientRib() != null ? invoice.clientRib() : "RIB non renseigné", fVal));
            clientBox.addCell(c2);
            doc.add(clientBox);

            // Financial Summary Table
            PdfPTable summary = new PdfPTable(4);
            summary.setWidthPercentage(100);
            summary.setSpacingAfter(16);
            addSummaryCell(summary, "Total COD Encaissé (" + invoice.totalDeliveredCount() + " livrés)", fmt(invoice.totalCodCollected()), lightBg, primary);
            addSummaryCell(summary, "Frais de Livraison", "-" + fmt(invoice.totalDeliveryFees()), lightBg, new Color(190, 18, 60));
            addSummaryCell(summary, "Frais de Retour (" + invoice.totalReturnedCount() + " retours)", "-" + fmt(invoice.totalReturnFees()), lightBg, new Color(190, 18, 60));
            addSummaryCell(summary, "NET À VERSER", fmt(invoice.netPayable()), new Color(209, 250, 229), emerald);
            doc.add(summary);

            // Items Table
            PdfPTable table = new PdfPTable(new float[]{1.5f, 1.8f, 1.1f, 1.2f, 1.0f, 1.0f, 1.1f});
            table.setWidthPercentage(100);
            String[] cols = {"N° Suivi", "Destinataire", "Ville", "Statut", "COD", "Frais", "Net"};
            for (String col : cols) {
                PdfPCell th = new PdfPCell(new Phrase(col, fTh));
                th.setBackgroundColor(primary);
                th.setPadding(7);
                th.setBorderColor(primary);
                table.addCell(th);
            }

            boolean alt = false;
            for (InvoiceLineItem item : invoice.items()) {
                Color bg = alt ? new Color(248, 250, 252) : Color.WHITE;
                alt = !alt;
                addCell(table, item.trackingCode(), fTd, bg, Element.ALIGN_LEFT);
                addCell(table, item.recipientName(), fTd, bg, Element.ALIGN_LEFT);
                addCell(table, item.cityGovernorate(), fTd, bg, Element.ALIGN_LEFT);
                addCell(table, item.status(), fTd, bg, Element.ALIGN_LEFT);
                addCell(table, fmt(item.codAmount()), fTd, bg, Element.ALIGN_RIGHT);
                addCell(table, "-" + fmt(item.feeApplied()), fTd, bg, Element.ALIGN_RIGHT);
                addCell(table, fmt(item.netLineAmount()), fTd, bg, Element.ALIGN_RIGHT);
            }
            doc.add(table);

            // Footer Total
            Paragraph netP = new Paragraph("\nMontant Net à Reverser : " + fmt(invoice.netPayable()), fTotal);
            netP.setAlignment(Element.ALIGN_RIGHT);
            doc.add(netP);

            if (invoice.paymentReference() != null && !invoice.paymentReference().isBlank()) {
                Paragraph refP = new Paragraph("Référence de virement : " + invoice.paymentReference(), fSub);
                refP.setAlignment(Element.ALIGN_RIGHT);
                doc.add(refP);
            }

            Paragraph footer = new Paragraph("\nDocument généré automatiquement par " + agencyName
                    + " — " + DateTimeFormatter.ISO_INSTANT.format(invoice.createdAt()), fSub);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération PDF facture", e);
        }
    }

    private void addSummaryCell(PdfPTable table, String label, String val, Color bg, Color valColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bg);
        cell.setPadding(9);
        cell.setBorderColor(Color.WHITE);
        cell.setBorderWidth(3);
        cell.addElement(new Paragraph(label, new Font(Font.HELVETICA, 7.5f, Font.BOLD, new Color(71, 85, 105))));
        cell.addElement(new Paragraph(val, new Font(Font.HELVETICA, 12, Font.BOLD, valColor)));
        table.addCell(cell);
    }

    private void addCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5.5f);
        cell.setBorderColor(new Color(226, 232, 240));
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private String fmt(BigDecimal val) {
        if (val == null) return "0.000 " + currency;
        return val.setScale(3, RoundingMode.HALF_UP).toPlainString() + " " + currency;
    }
}
