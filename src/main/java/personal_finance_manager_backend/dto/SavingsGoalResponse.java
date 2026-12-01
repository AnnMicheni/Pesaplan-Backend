package personal_finance_manager_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import personal_finance_manager_backend.model.SavingsGoal;

/** The JSON the frontend receives for a savings goal (see docs/API.md). */
public record SavingsGoalResponse(
        Long id,
        String name,
        BigDecimal targetAmount,
        LocalDate targetDate,
        BigDecimal currentAmount,
        BigDecimal remainingAmount,
        double progress,
        boolean completed
) {

    public static SavingsGoalResponse from(SavingsGoal goal) {
        return new SavingsGoalResponse(
                goal.getId(),
                goal.getName(),
                goal.getTargetAmount(),
                goal.getTargetDate(),
                goal.getCurrentAmount(),
                goal.getRemainingAmount(),
                goal.calculateProgress(),
                goal.isCompleted()
        );
    }
}
