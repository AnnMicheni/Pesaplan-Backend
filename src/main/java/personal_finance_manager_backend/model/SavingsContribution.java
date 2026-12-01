package personal_finance_manager_backend.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One deposit into a savings goal.
 * goalName is only filled in when contributions are listed for display.
 */
public class SavingsContribution {

    private Long id;
    private Long goalId;
    private String goalName;
    private BigDecimal amount;
    private LocalDate contributionDate;
    private String memo;

    // Default constructor (used by the repository row mapper)
    public SavingsContribution() {
    }

    // Constructor used by SavingsGoal.addContribution
    public SavingsContribution(Long goalId, BigDecimal amount,
                               LocalDate contributionDate, String memo) {
        this.goalId = goalId;
        this.amount = amount;
        this.contributionDate = contributionDate;
        this.memo = memo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGoalId() {
        return goalId;
    }

    public void setGoalId(Long goalId) {
        this.goalId = goalId;
    }

    public String getGoalName() {
        return goalName;
    }

    public void setGoalName(String goalName) {
        this.goalName = goalName;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getContributionDate() {
        return contributionDate;
    }

    public void setContributionDate(LocalDate contributionDate) {
        this.contributionDate = contributionDate;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        this.memo = memo;
    }
}
