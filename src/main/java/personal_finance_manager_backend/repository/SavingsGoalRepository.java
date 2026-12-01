package personal_finance_manager_backend.repository;

import java.util.List;
import java.util.Optional;

import personal_finance_manager_backend.model.SavingsGoal;

/**
 * Storage for savings goals. Every method takes the user's id, so one
 * user can never read or change another user's goals.
 *
 * Services depend on this interface, not on JDBC (Dependency Inversion).
 */
public interface SavingsGoalRepository {

    /** All of the user's goals with currentAmount filled in, nearest target date first. */
    List<SavingsGoal> findAllByUserId(Long userId);

    Optional<SavingsGoal> findByIdAndUserId(Long goalId, Long userId);

    /** Inserts a new goal and returns it with its generated id. */
    SavingsGoal save(SavingsGoal goal);

    /** Updates name, target amount and target date. */
    void update(SavingsGoal goal);

    /** Returns false when no goal with that id belongs to the user. */
    boolean deleteByIdAndUserId(Long goalId, Long userId);
}
