package personal_finance_manager_backend.service;

import java.util.List;

import personal_finance_manager_backend.dto.BudgetLimitRequest;
import personal_finance_manager_backend.dto.BudgetRequest;
import personal_finance_manager_backend.model.Budget;

/** Creating, reading, changing and deleting a user's monthly budgets. */
public interface BudgetService {

    /** period is "YYYY-MM"; null or blank means the current month. Budgets come back with spent filled in. */
    List<Budget> getBudgets(Long userId, String period);

    Budget createBudget(Long userId, BudgetRequest request);

    Budget updateLimit(Long userId, Long budgetId, BudgetLimitRequest request);

    void deleteBudget(Long userId, Long budgetId);
}
