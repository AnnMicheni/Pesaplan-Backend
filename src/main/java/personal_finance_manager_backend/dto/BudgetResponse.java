package personal_finance_manager_backend.dto;

import java.math.BigDecimal;

import personal_finance_manager_backend.model.Budget;

/** The JSON the frontend receives for a budget. */
public record BudgetResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String period,
        BigDecimal limitAmount,
        BigDecimal spent,
        BigDecimal remaining,
        double usagePercent,
        boolean exceeded
) {

    public static BudgetResponse from(Budget budget) {
        return new BudgetResponse(
                budget.getId(),
                budget.getCategoryId(),
                budget.getCategoryName(),
                budget.getPeriod().toString(),
                budget.getLimitAmount(),
                budget.getSpent(),
                budget.getRemaining(),
                budget.getUsagePercent(),
                budget.isExceeded()
        );
    }
}
