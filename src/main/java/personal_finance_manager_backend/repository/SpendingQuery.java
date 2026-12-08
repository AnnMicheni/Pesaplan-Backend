package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Answers "how much did this user spend in this category this month?".
 *
 * Kept separate from BudgetRepository (Single Responsibility): if the
 * transactions table changes, only the class that implements this changes.
 */
public interface SpendingQuery {

    BigDecimal totalExpenses(Long userId, Long categoryId, YearMonth period);
}
