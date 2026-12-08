package personal_finance_manager_backend.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Body for PUT /api/budgets/{id}. Only the limit can change. */
public record BudgetLimitRequest(

        @NotNull(message = "Enter a monthly limit.")
        @Positive(message = "Enter a limit greater than 0.")
        @Digits(integer = 13, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal limitAmount
) {
}
