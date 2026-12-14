
package personal_finance_manager_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import personal_finance_manager_backend.dto.DashboardResponse;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.DashboardRepository;
import personal_finance_manager_backend.repository.SavingsGoalRepository;
import personal_finance_manager_backend.repository.DashboardRepository.FinancialTotals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardServiceImplTest {

    private DashboardRepository dashboardRepository;
    private SavingsGoalRepository savingsGoalRepository;
    private BudgetService budgetService;

    private DashboardServiceImpl dashboardService;

    private final Long userId = 1L;

    @BeforeEach
    void setUp() {

        // Create mock dependencies
        dashboardRepository = mock(DashboardRepository.class);
        savingsGoalRepository = mock(SavingsGoalRepository.class);
        budgetService = mock(BudgetService.class);

        // Inject the dependencies into the service
        dashboardService = new DashboardServiceImpl(
                dashboardRepository,
                savingsGoalRepository,
                budgetService
        );
    }

    @Test
    void shouldReturnCompleteDashboardForUser() {

        // Arrange: Prepare financial totals
        when(dashboardRepository.getFinancialTotals(userId))
                .thenReturn(new FinancialTotals(
                        new BigDecimal("100000"),
                        new BigDecimal("40000"),
                        new BigDecimal("60000")
                ));

        // Arrange: Prepare monthly summary
        when(dashboardRepository.getMonthlySummary(userId))
                .thenReturn(List.of(
                        new DashboardResponse.MonthlySummary(
                                "December",
                                new BigDecimal("100000"),
                                new BigDecimal("40000")
                        )
                ));

        // Arrange: Prepare expense breakdown
        when(dashboardRepository.getExpenseBreakdown(userId))
                .thenReturn(List.of(
                        new DashboardResponse.CategoryBreakdown(
                                "Rent",
                                new BigDecimal("25000")
                        )
                ));

        // Arrange: Prepare recent transactions
        when(dashboardRepository.getRecentTransactions(userId))
                .thenReturn(List.of(
                        new DashboardResponse.RecentTransaction(
                                1L,
                                "INCOME",
                                "Salary",
                                "Employment",
                                new BigDecimal("100000"),
                                LocalDate.now()
                        )
                ));

        // Arrange: Prepare savings goal
        SavingsGoal savingsGoal = new SavingsGoal(
                userId,
                "Emergency Fund",
                new BigDecimal("100000"),
                LocalDate.now().plusMonths(6)
        );

        savingsGoal.setId(1L);
        savingsGoal.setCurrentAmount(new BigDecimal("25000"));

        when(savingsGoalRepository.findAllByUserId(userId))
                .thenReturn(List.of(savingsGoal));

        // Arrange: No budgets for this test
        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of());

        // Act: Retrieve dashboard
        DashboardResponse response =
                dashboardService.getDashboard(userId);

        // Assert: Verify dashboard information
        assertNotNull(response);

        assertEquals(new BigDecimal("100000"), response.totalIncome());
        assertEquals(new BigDecimal("40000"), response.totalExpenses());
        assertEquals(new BigDecimal("60000"), response.balance());

        assertEquals(new BigDecimal("25000"),
                response.totalSavingsContributions());

        assertEquals(1, response.monthlySummary().size());
        assertEquals(1, response.expenseBreakdown().size());
        assertEquals(1, response.recentTransactions().size());
        assertEquals(1, response.savingsGoals().size());

        assertEquals("Emergency Fund",
                response.savingsGoals().getFirst().name());

        assertEquals(new BigDecimal("25.0"),
                response.savingsGoals().getFirst().progressPercentage());
                response.savingsGoals().get(0).name());

        assertEquals(new BigDecimal("25.0"),
                response.savingsGoals().get(0).progressPercentage());

        assertTrue(response.budgets().isEmpty());
    }

    @Test
    void shouldReturnZeroSavingsWhenUserHasNoSavingsGoals() {

        // Arrange
        when(dashboardRepository.getFinancialTotals(userId))
                .thenReturn(new FinancialTotals(
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO
                ));

        when(dashboardRepository.getMonthlySummary(userId))
                .thenReturn(List.of());

        when(dashboardRepository.getExpenseBreakdown(userId))
                .thenReturn(List.of());

        when(dashboardRepository.getRecentTransactions(userId))
                .thenReturn(List.of());

        when(savingsGoalRepository.findAllByUserId(userId))
                .thenReturn(List.of());

        when(budgetService.getBudgets(userId, null))
                .thenReturn(List.of());

        // Act
        DashboardResponse response =
                dashboardService.getDashboard(userId);

        // Assert
        assertNotNull(response);

        assertEquals(BigDecimal.ZERO,
                response.totalSavingsContributions());

        assertTrue(response.savingsGoals().isEmpty());
        assertTrue(response.budgets().isEmpty());
    }
}
