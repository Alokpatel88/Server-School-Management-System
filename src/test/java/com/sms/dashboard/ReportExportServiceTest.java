package com.sms.dashboard;

import com.sms.dashboard.service.ReportExportService;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReportExportServiceTest {

    private final ReportExportService service = new ReportExportService();
    @Test
    void buildsValidPdfDocumentBytes() {
        byte[] pdf = service.buildPdf(
                "Test Report",
                new String[]{"Col1", "Col2"},
                List.<Object[]>of(new Object[]{"ADM-001", "Aarav"})
        );
        assertThat(pdf.length).isGreaterThan(100);
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void buildsValidExcelXlsxBytes() {
        byte[] xlsx = service.buildExcel(
                "Fees",
                new String[]{"Col1", "Col2"},
                List.<Object[]>of(new Object[]{"ADM-001", "5000.00"})
        );
        assertThat(xlsx.length).isGreaterThan(100);
        // XLSX files are ZIP archives starting with 'PK'
        assertThat(xlsx[0]).isEqualTo((byte) 'P');
        assertThat(xlsx[1]).isEqualTo((byte) 'K');
    }
}