
package personal_finance_manager_backend.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.ReportResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.ReportService;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;
    private final CurrentUserProvider currentUser;

    public ReportController(
            ReportService reportService,
            CurrentUserProvider currentUser) {

        this.reportService = reportService;
        this.currentUser = currentUser;
    }

    @GetMapping("/summary")
    public ReportResponse getReportSummary(
            @RequestParam(defaultValue = "6") int months) {

        Long userId = currentUser.getCurrentUserId();

        return reportService.getReportSummary(userId, months);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "6") int months,
            @RequestParam(defaultValue = "csv") String format) {

        if (!"csv".equalsIgnoreCase(format)) {
            throw new personal_finance_manager_backend.exception.BusinessRuleException(
                    "format",
                    "Only CSV export is currently supported."
            );
        }

        Long userId = currentUser.getCurrentUserId();

        String csv = reportService.exportReportCsv(userId, months);

        byte[] file = csv.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"pesaplan-report.csv\""
                )
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(file.length)
                .body(file);
    }
}
