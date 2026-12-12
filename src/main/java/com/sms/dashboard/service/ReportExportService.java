package com.sms.dashboard.service;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportExportService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public byte[] exportFeesReport(String format, String classCode) {
        String sql = "SELECT s.admission_no, CONCAT(s.first_name, ' ', COALESCE(s.last_name, '')), s.class_id, " +
                "(l.due_amount - l.discount_amount + l.late_fee_amount) AS net_due, l.paid_amount, l.status, CAST(l.due_date AS TEXT) " +
                "FROM fee_ledgers l JOIN students s ON s.id = l.student_id " +
                "WHERE l.deleted = FALSE AND s.deleted = FALSE " +
                (classCode != null && !classCode.isBlank() ? "AND LOWER(s.class_id) = LOWER(:cls) " : "") +
                "ORDER BY l.due_date ASC";
        var q = em.createNativeQuery(sql);
        if (classCode != null && !classCode.isBlank()) q.setParameter("cls", classCode.trim());
        List<Object[]> rows = q.getResultList();

        String[] headers = {"Admission No", "Student Name", "Class", "Net Due (INR)", "Paid (INR)", "Status", "Due Date"};
        return "EXCEL".equalsIgnoreCase(format)
                ? buildExcel("Fee Report", headers, rows)
                : buildPdf("Fee Ledgers & Collection Report", headers, rows);
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public byte[] exportAttendanceReport(String format, String classCode, LocalDate fromDate, LocalDate toDate) {
        LocalDate start = fromDate != null ? fromDate : LocalDate.now().withDayOfMonth(1);
        LocalDate end = toDate != null ? toDate : LocalDate.now();
        String sql = "SELECT s.admission_no, CONCAT(s.first_name, ' ', COALESCE(s.last_name, '')), a.class_code, " +
                "CAST(a.attendance_date AS TEXT), a.status, COALESCE(a.remarks, '') " +
                "FROM student_attendance a JOIN students s ON s.id = a.student_id " +
                "WHERE a.deleted = FALSE AND s.deleted = FALSE AND a.attendance_date BETWEEN :from AND :to " +
                (classCode != null && !classCode.isBlank() ? "AND LOWER(a.class_code) = LOWER(:cls) " : "") +
                "ORDER BY a.attendance_date DESC, s.admission_no ASC";
        var q = em.createNativeQuery(sql).setParameter("from", start).setParameter("to", end);
        if (classCode != null && !classCode.isBlank()) q.setParameter("cls", classCode.trim());
        List<Object[]> rows = q.getResultList();

        String[] headers = {"Admission No", "Student Name", "Class", "Date", "Status", "Remarks"};
        return "EXCEL".equalsIgnoreCase(format)
                ? buildExcel("Attendance Report", headers, rows)
                : buildPdf("Student Attendance Report (" + start + " to " + end + ")", headers, rows);
    }

    public byte[] buildPdf(String title, String[] headers, List<Object[]> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph(title, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            for (String h : headers) table.addCell(h);
            for (Object[] r : rows) {
                for (int i = 0; i < headers.length; i++) {
                    table.addCell(r[i] != null ? r[i].toString() : "");
                }
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("PDF export failed", ex);
        }
    }

    public byte[] buildExcel(String sheetName, String[] headers, List<Object[]> rows) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(sheetName);
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i]);
            }
            int rowIdx = 1;
            for (Object[] r : rows) {
                Row row = sheet.createRow(rowIdx++);
                for (int i = 0; i < headers.length; i++) {
                    row.createCell(i).setCellValue(r[i] != null ? r[i].toString() : "");
                }
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Excel export failed", ex);
        }
    }
}
