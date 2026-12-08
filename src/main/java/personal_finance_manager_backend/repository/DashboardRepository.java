
package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.util.List;

import personal_finance_manager_backend.dto.DashboardResponse;

public interface DashboardRepository {

    // Retrieve total income, expenses and balance.
    FinancialTotals getFinancialTotals(Long userId);

    // Retrieve monthly income and expenses for the last six months.
    List<DashboardResponse.MonthlySummary> getMonthlySummary(Long userId);

    // Retrieve expenses grouped by category for the current month.
    List<DashboardResponse.CategoryBreakdown> getExpenseBreakdown(Long userId);

    // Retrieve the five most recent transactions.
    List<DashboardResponse.RecentTransaction> getRecentTransactions(Long userId);

    record FinancialTotals(
            BigDecimal totalIncome,
            BigDecimal totalExpenses,
            BigDecimal balance
    ) {}
}
