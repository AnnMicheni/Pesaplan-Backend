package personal_finance_manager_backend.service;

import java.util.List;

import personal_finance_manager_backend.dto.SavingsGoalRequest;
import personal_finance_manager_backend.model.SavingsGoal;

/** Creating, reading, changing and deleting a user's savings goals. */
public interface SavingsGoalService {

    List<SavingsGoal> getGoals(Long userId);

    /** Throws ResourceNotFoundException if the goal does not exist or is not the user's. */
    SavingsGoal getGoal(Long userId, Long goalId);

    SavingsGoal createGoal(Long userId, SavingsGoalRequest request);

    SavingsGoal updateGoal(Long userId, Long goalId, SavingsGoalRequest request);

    void deleteGoal(Long userId, Long goalId);
}
