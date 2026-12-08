package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.dto.BudgetLimitRequest;
import personal_finance_manager_backend.dto.BudgetRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;
import personal_finance_manager_backend.repository.BudgetRepository;
import personal_finance_manager_backend.repository.SpendingQuery;

/** Service rules tested with mocked storage (no database). */
@ExtendWith(MockitoExtension.class)
class BudgetServiceImplTest {

    private static final Long USER_ID = 7L;
    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);
    private static final Category FOOD = new Category(1L, null, "Food & groceries", TransactionType.EXPENSE);
    private static final Category SALARY = new Category(10L, null, "Salary", TransactionType.INCOME);

    // "Today" is fixed in December 2026, so "current month" is predictable
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC);

    @Mock
    private BudgetRepository budgetRepository;

    @Mock
    private SpendingQuery spendingQuery;

    @Mock
    private CategoryService categoryService;

    private BudgetServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new BudgetServiceImpl(budgetRepository, spendingQuery, categoryService, clock);
    }

    private Budget budget(long id, long categoryId, String name, String limit) {
        Budget budget = new Budget(USER_ID, categoryId, name, new BigDecimal(limit), DECEMBER);
        budget.setId(id);
        return budget;
    }

    @Test
    void getBudgets_noPeriod_usesCurrentMonthFillsSpentAndSortsByUsage() {
        when(budgetRepository.findAllByUserIdAndPeriod(USER_ID, DECEMBER))
                .thenReturn(List.of(budget(1, 1, "Food & groceries", "10000"), budget(2, 3, "Housing", "15000")));
        when(spendingQuery.totalExpenses(USER_ID, 1L, DECEMBER)).thenReturn(new BigDecimal("2000"));
        when(spendingQuery.totalExpenses(USER_ID, 3L, DECEMBER)).thenReturn(new BigDecimal("15000"));

        List<Budget> budgets = service.getBudgets(USER_ID, null);

        assertThat(budgets).extracting(Budget::getCategoryName).containsExactly("Housing", "Food & groceries");
        assertThat(budgets.get(0).getUsagePercent()).isEqualTo(100.0);
        assertThat(budgets.get(1).getSpent()).isEqualByComparingTo("2000");
    }

    @Test
    void getBudgets_withPeriod_usesThatMonth() {
        YearMonth november = YearMonth.of(2026, 11);
        when(budgetRepository.findAllByUserIdAndPeriod(USER_ID, november)).thenReturn(List.of());

        assertThat(service.getBudgets(USER_ID, "2026-11")).isEmpty();
    }

    @Test
    void getBudgets_badPeriod_isRejected() {
        assertThatThrownBy(() -> service.getBudgets(USER_ID, "December"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Use the format YYYY-MM.");
        verifyNoInteractions(budgetRepository);
    }

    @Test
    void createBudget_savesWithCategoryIdAndName() {
        when(categoryService.findCategory(USER_ID, 1L)).thenReturn(Optional.of(FOOD));
        when(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(USER_ID, 1L, DECEMBER)).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> {
            Budget saved = invocation.getArgument(0);
            saved.setId(9L);
            return saved;
        });
        when(spendingQuery.totalExpenses(USER_ID, 1L, DECEMBER)).thenReturn(new BigDecimal("3000"));

        Budget created = service.createBudget(USER_ID, new BudgetRequest(1L, new BigDecimal("15000"), "2026-12"));

        ArgumentCaptor<Budget> captor = ArgumentCaptor.forClass(Budget.class);
        verify(budgetRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getCategoryId()).isEqualTo(1L);
        assertThat(captor.getValue().getCategoryName()).isEqualTo("Food & groceries");
        assertThat(captor.getValue().getPeriod()).isEqualTo(DECEMBER);
        assertThat(created.getId()).isEqualTo(9L);
        assertThat(created.getSpent()).isEqualByComparingTo("3000");
    }

    @Test
    void createBudget_unknownOrOtherUsersCategory_isRejected() {
        when(categoryService.findCategory(USER_ID, 99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createBudget(
                USER_ID, new BudgetRequest(99L, new BigDecimal("15000"), "2026-12")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Choose a valid category.");
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void createBudget_incomeCategory_isRejected() {
        when(categoryService.findCategory(USER_ID, 10L)).thenReturn(Optional.of(SALARY));

        assertThatThrownBy(() -> service.createBudget(
                USER_ID, new BudgetRequest(10L, new BigDecimal("15000"), "2026-12")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Budgets can only be set for expense categories.");
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void createBudget_duplicateCategoryForMonth_isRejectedAndNotSaved() {
        when(categoryService.findCategory(USER_ID, 1L)).thenReturn(Optional.of(FOOD));
        when(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(USER_ID, 1L, DECEMBER)).thenReturn(true);

        assertThatThrownBy(() -> service.createBudget(
                USER_ID, new BudgetRequest(1L, new BigDecimal("15000"), "2026-12")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("You already have a budget for this category this month.");
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void updateLimit_changesLimitAndPersists() {
        Budget existing = budget(4, 2, "Transport", "8000");
        when(budgetRepository.findByIdAndUserId(4L, USER_ID)).thenReturn(Optional.of(existing));
        when(spendingQuery.totalExpenses(USER_ID, 2L, DECEMBER)).thenReturn(new BigDecimal("5000"));

        Budget updated = service.updateLimit(USER_ID, 4L, new BudgetLimitRequest(new BigDecimal("10000")));

        verify(budgetRepository).updateLimit(existing);
        assertThat(updated.getLimitAmount()).isEqualByComparingTo("10000");
        assertThat(updated.getUsagePercent()).isEqualTo(50.0);
    }

    @Test
    void updateLimit_budgetOfAnotherUser_isNotUpdated() {
        when(budgetRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateLimit(USER_ID, 99L, new BudgetLimitRequest(BigDecimal.TEN)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(budgetRepository, never()).updateLimit(any());
    }

    @Test
    void deleteBudget_notOwnedOrMissing_throwsNotFound() {
        when(budgetRepository.deleteByIdAndUserId(99L, USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteBudget(USER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteBudget_owned_deletes() {
        when(budgetRepository.deleteByIdAndUserId(4L, USER_ID)).thenReturn(true);

        service.deleteBudget(USER_ID, 4L);

        verify(budgetRepository).deleteByIdAndUserId(4L, USER_ID);
    }
}