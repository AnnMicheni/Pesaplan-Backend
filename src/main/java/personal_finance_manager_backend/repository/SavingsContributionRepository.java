package personal_finance_manager_backend.repository;

import java.util.List;

import personal_finance_manager_backend.model.SavingsContribution;

/** Storage for deposits into savings goals. */
public interface SavingsContributionRepository {

    SavingsContribution save(SavingsContribution contribution);

    /** The user's latest contributions across all goals, newest first, with goalName filled in. */
    List<SavingsContribution> findRecentByUserId(Long userId, int limit);
}
