
package personal_finance_manager_backend.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Contains the financial figures displayed on the reports page.
 */
public record ReportResponse(

        int months,

        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal netSavings,

        double savingsRate,

        BigDecimal avgMonthlySpend,
        BigDecimal monthlyBudget,

        Changes changes,

        List<MonthlySummary> monthly,

        List<CategoryBreakdown> currentMonthBreakdown,

        List<CategoryBreakdown> categoryBreakdown

) {

    /**
     * Percentage changes compared with the previous
     * reporting period of equal length.
     */
    public record Changes(
            double income,
            double expenses
    ) {}

    /**
     * Income and expenses grouped by month.
     */
    public record MonthlySummary(
            String period,
            BigDecimal income,
            BigDecimal expenses
    ) {}

    /**
     * Spending grouped by category.
     */
    public record CategoryBreakdown(
            String categoryName,
            BigDecimal amount,
            double percent
    ) {}
}
