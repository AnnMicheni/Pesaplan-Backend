
package personal_finance_manager_backend.service;

import org.springframework.stereotype.Service;
import personal_finance_manager_backend.dto.DashboardResponse;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.DashboardRepository;
import personal_finance_manager_backend.repository.DashboardRepository.FinancialTotals;
import personal_finance_manager_backend.repository.SavingsGoalRepository;
import personal_finance_manager_backend.dto.BudgetResponse;

import java.math.BigDecimal;
import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final DashboardRepository dashboardRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final BudgetService budgetService;

    public DashboardServiceImpl(
            DashboardRepository dashboardRepository,
            SavingsGoalRepository savingsGoalRepository,
            BudgetService budgetService) {

        this.dashboardRepository = dashboardRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.budgetService = budgetService;
    }

    @Override
    public DashboardResponse getDashboard(Long userId) {

        // 1. Retrieve financial totals.
        FinancialTotals financialTotals =
                dashboardRepository.getFinancialTotals(userId);

        // 2. Retrieve monthly income and expenses.
        List<DashboardResponse.MonthlySummary> monthlySummary =
                dashboardRepository.getMonthlySummary(userId);

        // 3. Retrieve expense breakdown.
        List<DashboardResponse.CategoryBreakdown> expenseBreakdown =
                dashboardRepository.getExpenseBreakdown(userId);

        // 4. Retrieve recent transactions.
        List<DashboardResponse.RecentTransaction> recentTransactions =
                dashboardRepository.getRecentTransactions(userId);

        // 5. Retrieve the user's savings goals.
        List<SavingsGoal> savingsGoals =
                savingsGoalRepository.findAllByUserId(userId);

        // 6. Calculate total savings.
        BigDecimal totalSavings = BigDecimal.ZERO;

        for (SavingsGoal goal : savingsGoals) {
            totalSavings = totalSavings.add(goal.getCurrentAmount());
        }

        // 7. Convert savings goals into dashboard summaries.
        List<DashboardResponse.SavingsGoalSummary> savingsGoalSummaries =
                savingsGoals.stream()
                        .map(goal -> new DashboardResponse.SavingsGoalSummary(
                                goal.getId(),
                                goal.getName(),
                                goal.getTargetAmount(),
                                goal.getCurrentAmount(),
                                BigDecimal.valueOf(goal.calculateProgress()),
                                goal.getTargetDate()
                        ))
                        .toList();
        List<BudgetResponse> budgets = budgetService
                .getBudgets(userId, null)
                .stream()
                .map(BudgetResponse::from)
                .toList();

        // 8. Return the complete dashboard response.
        return new DashboardResponse(
                financialTotals.totalIncome(),
                financialTotals.totalExpenses(),
                financialTotals.balance(),
                totalSavings,
                monthlySummary,
                expenseBreakdown,
                recentTransactions,
                savingsGoalSummaries,
                budgets
        );
    }
}
