
package personal_finance_manager_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.dto.ReportResponse;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.repository.ReportRepository;
import personal_finance_manager_backend.repository.ReportRepository.CategoryTotal;
import personal_finance_manager_backend.repository.ReportRepository.FinancialTotals;
import personal_finance_manager_backend.repository.ReportRepository.MonthlyTotals;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private BudgetService budgetService;

    private ReportServiceImpl reportService;

    private final Long userId = 1L;

    private final Clock fixedClock = Clock.fixed(
            Instant.parse("2026-12-12T00:00:00Z"),
            ZoneOffset.UTC
    );

    @BeforeEach
    void setUp() {
        reportService = new ReportServiceImpl(
                reportRepository,
                budgetService,
                fixedClock
        );
    }

    @Test
    void shouldCalculateFinancialReportCorrectly() {

        // Current six-month reporting period:
        // July 2026 to December 2026.

        when(reportRepository.getTotals(
                eq(userId),
                eq(LocalDate.of(2026, 7, 1)),
                eq(LocalDate.of(2027, 1, 1))
        )).thenReturn(new FinancialTotals(
                new BigDecimal("200000"),
                new BigDecimal("75000")
        ));

        // Previous six-month period.
        when(reportRepository.getTotals(
                eq(userId),
                eq(LocalDate.of(2026, 1, 1)),
                eq(LocalDate.of(2026, 7, 1))
        )).thenReturn(new FinancialTotals(
                new BigDecimal("180000"),
                new BigDecimal("80000")
        ));

        when(reportRepository.getMonthlySummary(
                eq(userId), any(), any()
        )).thenReturn(List.of(
                new MonthlyTotals(
                        YearMonth.of(2026, 12),
                        new BigDecimal("50000"),
                        new BigDecimal("30000")
                )
        ));

        when(reportRepository.getExpenseBreakdown(
                eq(userId), any(), any()
        )).thenReturn(List.of(
                new CategoryTotal(
                        "Housing",
                        new BigDecimal("45000")
                ),
                new CategoryTotal(
                        "Food",
                        new BigDecimal("30000")
                )
        ));

        Budget budget = new Budget(
                userId,
                1L,
                "Monthly budget",
                new BigDecimal("48000"),
                YearMonth.of(2026, 12)
        );

        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of(budget));

        ReportResponse response =
                reportService.getReportSummary(userId, 6);

        assertEquals(6, response.months());

        assertEquals(
                new BigDecimal("200000"),
                response.totalIncome()
        );

        assertEquals(
                new BigDecimal("75000"),
                response.totalExpenses()
        );

        assertEquals(
                new BigDecimal("125000"),
                response.netSavings()
        );

        assertEquals(62.5, response.savingsRate(), 0.01);

        assertEquals(
                new BigDecimal("12500.00"),
                response.avgMonthlySpend()
        );

        assertEquals(
                new BigDecimal("48000"),
                response.monthlyBudget()
        );

        assertEquals(2, response.categoryBreakdown().size());

        assertEquals(
                60.0,
                response.categoryBreakdown().get(0).percent(),
                0.01
        );

        assertEquals(
                40.0,
                response.categoryBreakdown().get(1).percent(),
                0.01
        );
    }

    @Test
    void shouldRejectUnsupportedReportingPeriod() {

        assertThrows(
                BusinessRuleException.class,
                () -> reportService.getReportSummary(userId, 5)
        );

        verifyNoInteractions(reportRepository);
    }

    @Test
    void shouldHandleZeroIncomeWithoutDivisionByZero() {

        when(reportRepository.getTotals(
                eq(userId), any(), any()
        )).thenReturn(new FinancialTotals(
                BigDecimal.ZERO,
                new BigDecimal("10000")
        ));

        when(reportRepository.getMonthlySummary(
                eq(userId), any(), any()
        )).thenReturn(List.of());

        when(reportRepository.getExpenseBreakdown(
                eq(userId), any(), any()
        )).thenReturn(List.of());

        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of());

        ReportResponse response =
                reportService.getReportSummary(userId, 6);

        assertEquals(
                0.0,
                response.savingsRate(),
                0.01
        );

        assertEquals(
                new BigDecimal("-10000"),
                response.netSavings()
        );

        assertEquals(
                new BigDecimal("1666.67"),
                response.avgMonthlySpend()
        );
    }

    @Test
    void shouldCalculateZeroPercentageChangeWhenPreviousPeriodIsZero() {

        when(reportRepository.getTotals(
                eq(userId), any(), any()
        )).thenReturn(new FinancialTotals(
                new BigDecimal("100000"),
                new BigDecimal("50000")
        ));

        when(reportRepository.getMonthlySummary(
                eq(userId), any(), any()
        )).thenReturn(List.of());

        when(reportRepository.getExpenseBreakdown(
                eq(userId), any(), any()
        )).thenReturn(List.of());

        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of());

        ReportResponse response =
                reportService.getReportSummary(userId, 3);

        assertEquals(0.0, response.changes().income(), 0.01);
        assertEquals(0.0, response.changes().expenses(), 0.01);
    }

    @Test
    void shouldExportReportAsCsv() {

        when(reportRepository.getTotals(
                eq(userId), any(), any()
        )).thenReturn(new FinancialTotals(
                new BigDecimal("100000"),
                new BigDecimal("40000")
        ));

        when(reportRepository.getMonthlySummary(
                eq(userId), any(), any()
        )).thenReturn(List.of(
                new MonthlyTotals(
                        YearMonth.of(2026, 12),
                        new BigDecimal("100000"),
                        new BigDecimal("40000")
                )
        ));

        when(reportRepository.getExpenseBreakdown(
                eq(userId), any(), any()
        )).thenReturn(List.of());

        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of());

        String csv = reportService.exportReportCsv(userId, 6);

        assertTrue(csv.contains("Month,Income,Expenses,Net Savings"));
        assertTrue(csv.contains("2026-12,100000,40000,60000"));
        assertTrue(csv.contains("Total Income,100000"));
        assertTrue(csv.contains("Total Expenses,40000"));
        assertTrue(csv.contains("Net Savings,60000"));
        assertTrue(csv.contains("Savings Rate,60.0%"));
    }
}
