package com.sms.fee.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sms.fee.domain.FeeLedger;
import com.sms.fee.domain.FeeLedgerRepository;
import com.sms.fee.domain.Payment;
import com.sms.fee.domain.PaymentRepository;
import com.sms.shared.exception.ResourceNotFoundException;
import com.sms.shared.tenant.TenantContext;
import com.sms.student.StudentInternalApi;
import com.sms.student.StudentSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;

/**
 * Generates clean, auditable PDF fee payment receipts on demand using OpenPDF.
 */
@Service
@RequiredArgsConstructor
public class PaymentReceiptService {

    private final PaymentRepository paymentRepository;
    private final FeeLedgerRepository ledgerRepository;
    private final StudentInternalApi studentInternalApi;

    @Transactional(readOnly = true)
    public byte[] generateReceiptPdf(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        FeeLedger ledger = ledgerRepository.findById(payment.getLedgerId())
                .orElseThrow(() -> new ResourceNotFoundException("FeeLedger", payment.getLedgerId()));
        StudentSummary student = studentInternalApi.getStudentSummary(payment.getStudentId());

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

            doc.add(new Paragraph("FEE PAYMENT RECEIPT", titleFont));
            doc.add(new Paragraph("School Tenant: " + TenantContext.getCurrentTenant().toUpperCase(), subFont));
            doc.add(new Paragraph("Receipt #: RCPT-" + payment.getId() + "   |   Date: " + payment.getPaidAt(), subFont));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            addRow(table, "Student Name", student.fullName());
            addRow(table, "Admission No", student.admissionNo());
            addRow(table, "Class / Section", student.classId() + (student.section() != null ? " - " + student.section() : ""));
            addRow(table, "Ledger ID", "#" + ledger.getId());
            addRow(table, "Amount Paid (INR)", payment.getAmount().toPlainString());
            addRow(table, "Payment Mode", payment.getPaymentMode());
            addRow(table, "Transaction Ref", payment.getTransactionRef() != null ? payment.getTransactionRef() : "N/A");
            addRow(table, "Remaining Ledger Balance (INR)", ledger.getRemainingAmount().toPlainString());
            addRow(table, "Ledger Status", ledger.getStatus());
            if (payment.isReversal()) {
                addRow(table, "Entry Type", "REVERSAL of Payment #" + payment.getReversedPaymentId());
            }

            doc.add(table);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("This is a system-generated receipt from SMS Enterprise ERP.", subFont));
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF receipt", ex);
        }
    }

    private void addRow(PdfPTable table, String key, String value) {
        table.addCell(key);
        table.addCell(value != null ? value : "-");
    }
}
