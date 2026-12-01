package personal_finance_manager_backend.model;

import personal_finance_manager_backend.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A savings target owned by one user.
 *
 * The goal itself knows how to work out its progress and whether it can
 * accept money (encapsulation). currentAmount is the sum of all
 * contributions and is filled in by the repository when the goal is loaded.
 */
public class SavingsGoal {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private Long id;
    private Long userId;
    private String name;
    private BigDecimal targetAmount;
    private LocalDate targetDate;
    private BigDecimal currentAmount = BigDecimal.ZERO;
    private LocalDateTime createdAt;

    // Default constructor (used by the repository row mapper)
    public SavingsGoal() {
    }

    // Constructor for creating a new goal
    public SavingsGoal(Long userId, String name,
                       BigDecimal targetAmount, LocalDate targetDate) {
        this.userId = userId;
        this.name = name;
        this.targetAmount = targetAmount;
        this.targetDate = targetDate;
    }

    // ---------- Behaviour ----------

    /**
     * Records money added to this goal and returns the contribution to be saved.
     * Rejects zero or negative amounts and goals that are already complete.
     */
    public SavingsContribution addContribution(BigDecimal amount, String memo, LocalDate date) {
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException("amount", "Enter an amount greater than 0.");
        }
        if (isCompleted()) {
            throw new BusinessRuleException("amount", "This goal is already complete.");
        }

        currentAmount = currentAmount.add(amount);
        return new SavingsContribution(id, amount, date, memo);
    }

    /** Percentage saved, rounded to 2 decimal places and capped at 100. */
    public double calculateProgress() {
        if (targetAmount == null || targetAmount.signum() <= 0) {
            return 0;
        }
        BigDecimal percent = currentAmount
                .multiply(ONE_HUNDRED)
                .divide(targetAmount, 2, RoundingMode.HALF_UP);
        return percent.min(ONE_HUNDRED).doubleValue();
    }

    /** How much is still needed. Never negative, even if the user saved extra. */
    public BigDecimal getRemainingAmount() {
        BigDecimal remaining = targetAmount.subtract(currentAmount);
        return remaining.signum() > 0 ? remaining : BigDecimal.ZERO;
    }

    public boolean isCompleted() {
        return currentAmount.compareTo(targetAmount) >= 0;
    }

    // ---------- Getters and setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(BigDecimal targetAmount) {
        this.targetAmount = targetAmount;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }

    public BigDecimal getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(BigDecimal currentAmount) {
        this.currentAmount = currentAmount == null ? BigDecimal.ZERO : currentAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
