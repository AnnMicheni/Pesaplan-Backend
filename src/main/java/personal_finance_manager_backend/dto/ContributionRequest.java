package personal_finance_manager_backend.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Body for POST /api/goals/{goalId}/contributions. */
public record ContributionRequest(

        @NotNull(message = "Enter an amount.")
        @Positive(message = "Enter an amount greater than 0.")
        @Digits(integer = 12, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal amount,

        @Size(max = 60, message = "Keep the note under 60 characters.")
        String memo
) {
}
