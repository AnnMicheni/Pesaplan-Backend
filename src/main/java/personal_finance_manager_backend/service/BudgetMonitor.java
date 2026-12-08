package personal_finance_manager_backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.BudgetAlert;

/**
 * Decides which budgets need a warning (Overspending Detection).
 * Alerts are worked out from the current month's figures each time,
 * so they disappear by themselves when a limit is raised or a transaction removed.
 */
@Service
public class BudgetMonitor {

    static final double WARNING_PERCENT = 80;
    static final double LIMIT_PERCENT = 100;

    private final BudgetService budgetService;

    public BudgetMonitor(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    /** Alerts for the user's budgets this month, most serious first. */
    public List<BudgetAlert> getAlerts(Long userId) {
        return budgetService.getBudgets(userId, null)
                .stream()
                .map(this::check)
                .flatMap(Optional::stream)
                .toList();
    }

    /** Returns an alert if this budget is at 80% or more, otherwise nothing. */
    Optional<BudgetAlert> check(Budget budget) {
        if (!budget.hasReached(WARNING_PERCENT)) {
            return Optional.empty();
        }

        long used = Math.round(budget.getUsagePercent());
        String category = budget.getCategoryName();
        boolean atLimit = budget.hasReached(LIMIT_PERCENT);

        String title = budget.isExceeded()
                ? category + " budget exceeded"
                : atLimit ? category + " budget fully used" : category + " budget almost used";

        return Optional.of(new BudgetAlert(
                "budget-" + budget.getId(),
                budget.getId(),
                atLimit ? "danger" : "warning",
                title,
                "You have used " + used + "% of your " + category + " budget this month."
        ));
    }
}
