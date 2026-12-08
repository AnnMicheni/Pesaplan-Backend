package personal_finance_manager_backend.service;

import java.time.Clock;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.dto.BudgetLimitRequest;
import personal_finance_manager_backend.dto.BudgetRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.repository.BudgetRepository;
import personal_finance_manager_backend.repository.SpendingQuery;

@Service
public class BudgetServiceImpl implements BudgetService {

    private static final String NOT_FOUND = "Budget not found.";

    private final BudgetRepository budgetRepository;
    private final SpendingQuery spendingQuery;
    private final CategoryService categoryService;
    private final Clock clock;

    public BudgetServiceImpl(BudgetRepository budgetRepository,
                             SpendingQuery spendingQuery,
                             CategoryService categoryService,
                             Clock clock) {
        this.budgetRepository = budgetRepository;
        this.spendingQuery = spendingQuery;
        this.categoryService = categoryService;
        this.clock = clock;
    }

    @Override
    public List<Budget> getBudgets(Long userId, String period) {
        YearMonth month = parsePeriod(period);

        return budgetRepository.findAllByUserIdAndPeriod(userId, month)
                .stream()
                .map(this::withSpent)
                // most used first, so the frontend shows the riskiest budgets at the top
                .sorted(Comparator.comparingDouble(Budget::getUsagePercent).reversed())
                .toList();
    }

    @Override
    public Budget createBudget(Long userId, BudgetRequest request) {
        YearMonth month = parsePeriod(request.period());

        // The category must exist, be the user's (or built in) and be an expense category
        Category category = categoryService.findCategory(userId, request.categoryId())
                .orElseThrow(() -> new BusinessRuleException("categoryId", "Choose a valid category."));
        if (!category.isExpense()) {
            throw new BusinessRuleException("categoryId", "Budgets can only be set for expense categories.");
        }

        if (budgetRepository.existsByUserIdAndCategoryIdAndPeriod(userId, category.getId(), month)) {
            throw new BusinessRuleException("categoryId",
                    "You already have a budget for this category this month.");
        }

        Budget saved = budgetRepository.save(new Budget(
                userId, category.getId(), category.getName(), request.limitAmount(), month));
        return withSpent(saved);
    }

    @Override
    public Budget updateLimit(Long userId, Long budgetId, BudgetLimitRequest request) {
        Budget budget = budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));

        budget.setLimitAmount(request.limitAmount());
        budgetRepository.updateLimit(budget);
        return withSpent(budget);
    }

    @Override
    public void deleteBudget(Long userId, Long budgetId) {
        if (!budgetRepository.deleteByIdAndUserId(budgetId, userId)) {
            throw new ResourceNotFoundException(NOT_FOUND);
        }
    }

    private Budget withSpent(Budget budget) {
        budget.setSpent(spendingQuery.totalExpenses(
                budget.getUserId(), budget.getCategoryId(), budget.getPeriod()));
        return budget;
    }

    private YearMonth parsePeriod(String period) {
        if (period == null || period.isBlank()) {
            return YearMonth.now(clock);
        }
        try {
            return YearMonth.parse(period.trim());
        } catch (DateTimeParseException exception) {
            throw new BusinessRuleException("period", "Use the format YYYY-MM.");
        }
    }
}
