package personal_finance_manager_backend.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Body for POST /api/budgets. period is "YYYY-MM", e.g. "2026-12". */
public record BudgetRequest(

        @NotNull(message = "Choose a category.")
        Long categoryId,

        @NotNull(message = "Enter a monthly limit.")
        @Positive(message = "Enter a limit greater than 0.")
        @Digits(integer = 13, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal limitAmount,

        @NotBlank(message = "Choose a month.")
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Use the format YYYY-MM.")
        String period
) {
}
