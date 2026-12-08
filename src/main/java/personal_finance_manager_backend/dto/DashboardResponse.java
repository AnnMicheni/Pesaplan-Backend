
package personal_finance_manager_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal balance,
        BigDecimal totalSavingsContributions,
        List<MonthlySummary> monthlySummary,
        List<CategoryBreakdown> expenseBreakdown,
        List<RecentTransaction> recentTransactions,
        List<SavingsGoalSummary> savingsGoals,
        List<BudgetResponse> budgets
) {

    public record MonthlySummary(
            String month,
            BigDecimal income,
            BigDecimal expenses
    ) {}

    public record CategoryBreakdown(
            String category,
            BigDecimal total
    ) {}

    public record RecentTransaction(
            Long id,
            String type,
            String description,
            String category,
            BigDecimal amount,
            LocalDate transactionDate
    ) {}

    public record SavingsGoalSummary(
            Long id,
            String name,
            BigDecimal targetAmount,
            BigDecimal currentAmount,
            BigDecimal progressPercentage,
            LocalDate targetDate
    ) {}
}
