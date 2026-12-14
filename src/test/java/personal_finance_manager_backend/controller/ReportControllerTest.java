
package personal_finance_manager_backend.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import personal_finance_manager_backend.dto.ReportResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.ReportService;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReportControllerTest {

    private MockMvc mockMvc;

    private ReportService reportService;
    private CurrentUserProvider currentUser;

    @BeforeEach
    void setUp() {

        reportService = mock(ReportService.class);
        currentUser = mock(CurrentUserProvider.class);

        ReportController controller =
                new ReportController(
                        reportService,
                        currentUser
                );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void shouldReturnReportSummary() throws Exception {

        Long userId = 1L;

        ReportResponse response = new ReportResponse(
                6,
                new BigDecimal("200000"),
                new BigDecimal("75000"),
                new BigDecimal("125000"),
                62.5,
                new BigDecimal("12500.00"),
                new BigDecimal("48000"),
                new ReportResponse.Changes(12.5, -6.25),
                List.of(),
                List.of(),
                List.of()
        );

        when(currentUser.getCurrentUserId())
                .thenReturn(userId);

        when(reportService.getReportSummary(userId, 6))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/reports/summary")
                                .param("months", "6")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.months").value(6))
                .andExpect(jsonPath("$.totalIncome").value(200000))
                .andExpect(jsonPath("$.totalExpenses").value(75000))
                .andExpect(jsonPath("$.netSavings").value(125000))
                .andExpect(jsonPath("$.savingsRate").value(62.5));

        verify(reportService).getReportSummary(userId, 6);
    }

    @Test
    void shouldExportReportAsCsv() throws Exception {

        Long userId = 1L;

        String csv = """
                Month,Income,Expenses,Net Savings
                2026-12,100000,40000,60000

                Total Income,100000
                Total Expenses,40000
                Net Savings,60000
                Savings Rate,60.0%
                """;

        when(currentUser.getCurrentUserId())
                .thenReturn(userId);

        when(reportService.exportReportCsv(userId, 6))
                .thenReturn(csv);

        mockMvc.perform(
                        get("/api/reports/export")
                                .param("months", "6")
                                .param("format", "csv")
                )
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Content-Type",
                        "text/csv"
                ))
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"pesaplan-report.csv\""
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "Total Income,100000"
                        )
                ));

        verify(reportService).exportReportCsv(userId, 6);
    }
}
