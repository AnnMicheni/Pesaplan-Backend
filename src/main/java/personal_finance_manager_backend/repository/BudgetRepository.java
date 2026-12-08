package personal_finance_manager_backend.repository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import personal_finance_manager_backend.model.Budget;

/**
 * Storage for budgets. Every method takes the user's id, so a user can
 * never see or change another user's budgets. Spent amounts are not stored
 * here: they come from SpendingQuery.
 */
public interface BudgetRepository {

    /** Budgets with categoryName filled in, sorted by category name. */
    List<Budget> findAllByUserIdAndPeriod(Long userId, YearMonth period);

    Optional<Budget> findByIdAndUserId(Long budgetId, Long userId);

    boolean existsByUserIdAndCategoryIdAndPeriod(Long userId, Long categoryId, YearMonth period);

    Budget save(Budget budget);

    void updateLimit(Budget budget);

    /** Returns false when no budget with that id belongs to the user. */
    boolean deleteByIdAndUserId(Long budgetId, Long userId);
}
