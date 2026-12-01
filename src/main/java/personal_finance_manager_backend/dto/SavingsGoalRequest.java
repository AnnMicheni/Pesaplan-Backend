package personal_finance_manager_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Body for POST /api/goals and PUT /api/goals/{id}. */
public record SavingsGoalRequest(

        @NotBlank(message = "Give the goal a name.")
        @Size(max = 40, message = "Keep the name under 40 characters.")
        String name,

        @NotNull(message = "Enter a target amount.")
        @Positive(message = "Enter a target greater than 0.")
        @Digits(integer = 12, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal targetAmount,

        @NotNull(message = "Choose a target date.")
        @Future(message = "The target date must be in the future.")
        LocalDate targetDate
) {
}
