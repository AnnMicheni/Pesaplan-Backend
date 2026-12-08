
package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface ReportRepository {

    // Retrieve income and expenses within a reporting period.
    FinancialTotals getTotals(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    // Retrieve monthly income and expenses, including months with no transactions.
    List<MonthlyTotals> getMonthlySummary(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    // Retrieve expense totals grouped by category within a date range.
    List<CategoryTotal> getExpenseBreakdown(
            Long userId,
            LocalDate startDate,
            LocalDate endDate
    );

    record FinancialTotals(
            BigDecimal totalIncome,
            BigDecimal totalExpenses
    ) {}

    record MonthlyTotals(
            YearMonth period,
            BigDecimal income,
            BigDecimal expenses
    ) {}

    record CategoryTotal(
            String categoryName,
            BigDecimal amount
    ) {}
}
