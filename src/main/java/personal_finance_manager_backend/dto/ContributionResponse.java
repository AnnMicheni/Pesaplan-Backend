package personal_finance_manager_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import personal_finance_manager_backend.model.SavingsContribution;

/** The JSON the frontend receives for one contribution (see docs/API.md). */
public record ContributionResponse(
        Long id,
        Long goalId,
        String goalName,
        BigDecimal amount,
        LocalDate date,
        String memo
) {

    public static ContributionResponse from(SavingsContribution contribution) {
        return new ContributionResponse(
                contribution.getId(),
                contribution.getGoalId(),
                contribution.getGoalName(),
                contribution.getAmount(),
                contribution.getContributionDate(),
                contribution.getMemo()
        );
    }
}
