package personal_finance_manager_backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;

/** Plain unit tests: no Spring, no database, no mocks. */
class BudgetTest {

    private Budget budget(String limit, String spent) {
        Budget budget = new Budget(1L, 1L, "Food", new BigDecimal(limit), YearMonth.of(2026, 12));
        budget.setSpent(new BigDecimal(spent));
        return budget;
    }

    @Test
    void newBudget_startsWithNothingSpent() {
        Budget budget = new Budget(1L, 1L, "Food", new BigDecimal("15000"), YearMonth.of(2026, 12));

        assertThat(budget.getSpent()).isEqualByComparingTo("0");
        assertThat(budget.getRemaining()).isEqualByComparingTo("15000");
        assertThat(budget.getUsagePercent()).isZero();
    }

    @Test
    void getUsagePercent_halfSpent_returns50() {
        assertThat(budget("8000", "4000").getUsagePercent()).isEqualTo(50.0);
    }

    @Test
    void getUsagePercent_roundsToTwoDecimals() {
        assertThat(budget("15000", "11500").getUsagePercent()).isEqualTo(76.67);
    }

    @Test
    void getUsagePercent_overspent_goesAbove100() {
        assertThat(budget("5000", "6000").getUsagePercent()).isEqualTo(120.0);
    }

    @Test
    void getRemaining_overspent_isNegative() {
        assertThat(budget("5000", "6000").getRemaining()).isEqualByComparingTo("-1000");
    }

    @Test
    void isExceeded_exactlyAtLimit_isFalse() {
        assertThat(budget("15000", "15000").isExceeded()).isFalse();
    }

    @Test
    void isExceeded_oneCentOver_isTrue() {
        assertThat(budget("15000", "15000.01").isExceeded()).isTrue();
    }

    @Test
    void hasReached_comparesUsageWithThreshold() {
        Budget budget = budget("10000", "8000");

        assertThat(budget.hasReached(80)).isTrue();
        assertThat(budget.hasReached(80.01)).isFalse();
    }

    @Test
    void setSpent_null_meansZero() {
        Budget budget = budget("10000", "500");
        budget.setSpent(null);

        assertThat(budget.getSpent()).isEqualByComparingTo("0");
    }
}
