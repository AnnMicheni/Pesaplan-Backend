package personal_finance_manager_backend.service;

import java.util.List;

import personal_finance_manager_backend.dto.ContributionRequest;
import personal_finance_manager_backend.model.SavingsContribution;
import personal_finance_manager_backend.model.SavingsGoal;

/** Adding money to goals and listing recent deposits. */
public interface SavingsContributionService {

    /** Saves the contribution and returns the goal with its new progress. */
    SavingsGoal addContribution(Long userId, Long goalId, ContributionRequest request);

    List<SavingsContribution> getRecentContributions(Long userId, int limit);
}
