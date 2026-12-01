package personal_finance_manager_backend.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import personal_finance_manager_backend.exception.BusinessRuleException;

/** Plain unit tests: no Spring, no database, no mocks. */
class SavingsGoalTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    private SavingsGoal goal(String target, String saved) {
        SavingsGoal goal = new SavingsGoal(1L, "Emergency Fund", new BigDecimal(target), LocalDate.of(2027, 6, 30));
        goal.setId(10L);
        goal.setCurrentAmount(new BigDecimal(saved));
        return goal;
    }

    @Test
    void newGoal_startsWithNothingSaved() {
        SavingsGoal goal = new SavingsGoal(1L, "Laptop", new BigDecimal("120000"), LocalDate.of(2027, 8, 1));

        assertThat(goal.getCurrentAmount()).isEqualByComparingTo("0");
        assertThat(goal.calculateProgress()).isZero();
        assertThat(goal.isCompleted()).isFalse();
    }

    @Test
    void calculateProgress_partlySaved_returnsPercentage() {
        assertThat(goal("100000", "60000").calculateProgress()).isEqualTo(60.0);
    }

    @Test
    void calculateProgress_roundsToTwoDecimals() {
        assertThat(goal("30000", "10000").calculateProgress()).isEqualTo(33.33);
    }

    @Test
    void calculateProgress_savedMoreThanTarget_isCappedAt100() {
        assertThat(goal("80000", "95000").calculateProgress()).isEqualTo(100.0);
    }

    @Test
    void getRemainingAmount_partlySaved_returnsDifference() {
        assertThat(goal("100000", "60000").getRemainingAmount()).isEqualByComparingTo("40000");
    }

    @Test
    void getRemainingAmount_savedMoreThanTarget_isZeroNotNegative() {
        assertThat(goal("80000", "95000").getRemainingAmount()).isEqualByComparingTo("0");
    }

    @Test
    void isCompleted_exactlyAtTarget_returnsTrue() {
        assertThat(goal("50000", "50000").isCompleted()).isTrue();
    }

    @Test
    void isCompleted_justBelowTarget_returnsFalse() {
        assertThat(goal("50000", "49999.99").isCompleted()).isFalse();
    }

    @Test
    void addContribution_increasesSavedAmountAndReturnsContribution() {
        SavingsGoal goal = goal("100000", "60000");

        SavingsContribution contribution = goal.addContribution(new BigDecimal("10000"), "Bonus", TODAY);

        assertThat(goal.getCurrentAmount()).isEqualByComparingTo("70000");
        assertThat(goal.calculateProgress()).isEqualTo(70.0);
        assertThat(contribution.getGoalId()).isEqualTo(10L);
        assertThat(contribution.getAmount()).isEqualByComparingTo("10000");
        assertThat(contribution.getContributionDate()).isEqualTo(TODAY);
        assertThat(contribution.getMemo()).isEqualTo("Bonus");
    }

    @Test
    void addContribution_thatReachesTarget_completesGoal() {
        SavingsGoal goal = goal("100000", "95000");

        goal.addContribution(new BigDecimal("5000"), "Last push", TODAY);

        assertThat(goal.isCompleted()).isTrue();
    }

    @Test
    void addContribution_toCompletedGoal_isRejected() {
        SavingsGoal goal = goal("50000", "50000");

        assertThatThrownBy(() -> goal.addContribution(new BigDecimal("100"), "Extra", TODAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("This goal is already complete.");
        assertThat(goal.getCurrentAmount()).isEqualByComparingTo("50000");
    }

    @Test
    void addContribution_zeroOrNegativeAmount_isRejected() {
        SavingsGoal goal = goal("100000", "0");

        assertThatThrownBy(() -> goal.addContribution(BigDecimal.ZERO, null, TODAY))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> goal.addContribution(new BigDecimal("-500"), null, TODAY))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(goal.getCurrentAmount()).isEqualByComparingTo("0");
    }
}
