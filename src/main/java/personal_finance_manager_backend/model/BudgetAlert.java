package personal_finance_manager_backend.model;

/**
 * A warning shown in the frontend's notification bell.
 * level is "warning" (80% or more used) or "danger" (limit reached or exceeded).
 */
public record BudgetAlert(
        String id,
        Long budgetId,
        String level,
        String title,
        String message
) {
}
