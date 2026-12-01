package personal_finance_manager_backend.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.dto.ContributionRequest;
import personal_finance_manager_backend.model.SavingsContribution;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.SavingsContributionRepository;

@Service
public class SavingsContributionServiceImpl implements SavingsContributionService {

    static final String DEFAULT_MEMO = "Manual contribution";
    static final int MAX_LIMIT = 100;

    private final SavingsGoalService goalService;
    private final SavingsContributionRepository contributionRepository;
    private final Clock clock;

    public SavingsContributionServiceImpl(SavingsGoalService goalService,
                                          SavingsContributionRepository contributionRepository,
                                          Clock clock) {
        this.goalService = goalService;
        this.contributionRepository = contributionRepository;
        this.clock = clock;
    }

    @Override
    public SavingsGoal addContribution(Long userId, Long goalId, ContributionRequest request) {
        // 404 if the goal is missing or belongs to someone else
        SavingsGoal goal = goalService.getGoal(userId, goalId);

        // The goal enforces its own rules (amount > 0, not already complete)
        SavingsContribution contribution = goal.addContribution(
                request.amount(),
                memoOrDefault(request.memo()),
                LocalDate.now(clock)
        );

        contributionRepository.save(contribution);
        return goal;
    }

    @Override
    public List<SavingsContribution> getRecentContributions(Long userId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, MAX_LIMIT));
        return contributionRepository.findRecentByUserId(userId, safeLimit);
    }

    private String memoOrDefault(String memo) {
        return memo == null || memo.isBlank() ? DEFAULT_MEMO : memo.trim();
    }
}
