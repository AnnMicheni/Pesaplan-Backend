package personal_finance_manager_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.dto.SavingsGoalRequest;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.SavingsGoalRepository;

@Service
public class SavingsGoalServiceImpl implements SavingsGoalService {

    private static final String NOT_FOUND = "Savings goal not found.";

    private final SavingsGoalRepository goalRepository;

    public SavingsGoalServiceImpl(SavingsGoalRepository goalRepository) {
        this.goalRepository = goalRepository;
    }

    @Override
    public List<SavingsGoal> getGoals(Long userId) {
        return goalRepository.findAllByUserId(userId);
    }

    @Override
    public SavingsGoal getGoal(Long userId, Long goalId) {
        return goalRepository.findByIdAndUserId(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
    }

    @Override
    public SavingsGoal createGoal(Long userId, SavingsGoalRequest request) {
        SavingsGoal goal = new SavingsGoal(
                userId,
                request.name().trim(),
                request.targetAmount(),
                request.targetDate()
        );
        return goalRepository.save(goal);
    }

    @Override
    public SavingsGoal updateGoal(Long userId, Long goalId, SavingsGoalRequest request) {
        SavingsGoal goal = getGoal(userId, goalId);

        goal.setName(request.name().trim());
        goal.setTargetAmount(request.targetAmount());
        goal.setTargetDate(request.targetDate());

        goalRepository.update(goal);
        return goal;
    }

    @Override
    public void deleteGoal(Long userId, Long goalId) {
        boolean deleted = goalRepository.deleteByIdAndUserId(goalId, userId);
        if (!deleted) {
            throw new ResourceNotFoundException(NOT_FOUND);
        }
    }
}
