package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.BudgetAlert;

@ExtendWith(MockitoExtension.class)
class BudgetMonitorTest {

    private static final Long USER_ID = 7L;

    @Mock
    private BudgetService budgetService;

    @InjectMocks
    private BudgetMonitor monitor;

    private Budget budget(long id, String category, String limit, String spent) {
        Budget budget = new Budget(USER_ID, id + 100, category, new BigDecimal(limit), YearMonth.of(2026, 12));
        budget.setId(id);
        budget.setSpent(new BigDecimal(spent));
        return budget;
    }

    @Test
    void under80Percent_noAlert() {
        assertThat(monitor.check(budget(1, "Food", "10000", "7999"))).isEmpty();
    }

    @Test
    void at80Percent_warning() {
        BudgetAlert alert = monitor.check(budget(1, "Food", "10000", "8000")).orElseThrow();

        assertThat(alert.level()).isEqualTo("warning");
        assertThat(alert.title()).isEqualTo("Food budget almost used");
        assertThat(alert.message()).isEqualTo("You have used 80% of your Food budget this month.");
        assertThat(alert.id()).isEqualTo("budget-1");
    }

    @Test
    void exactlyAtLimit_dangerButNotExceeded() {
        BudgetAlert alert = monitor.check(budget(2, "Rent", "15000", "15000")).orElseThrow();

        assertThat(alert.level()).isEqualTo("danger");
        assertThat(alert.title()).isEqualTo("Rent budget fully used");
    }

    @Test
    void overLimit_dangerExceeded() {
        BudgetAlert alert = monitor.check(budget(3, "Transport", "5000", "6000")).orElseThrow();

        assertThat(alert.level()).isEqualTo("danger");
        assertThat(alert.title()).isEqualTo("Transport budget exceeded");
        assertThat(alert.message()).contains("120%");
    }

    @Test
    void getAlerts_onlyReturnsBudgetsThatNeedOne() {
        when(budgetService.getBudgets(USER_ID, null)).thenReturn(List.of(
                budget(3, "Transport", "5000", "6000"),
                budget(1, "Food", "10000", "8500"),
                budget(4, "Fun", "5000", "100")));

        List<BudgetAlert> alerts = monitor.getAlerts(USER_ID);

        assertThat(alerts).extracting(BudgetAlert::budgetId).containsExactly(3L, 1L);
    }
}
