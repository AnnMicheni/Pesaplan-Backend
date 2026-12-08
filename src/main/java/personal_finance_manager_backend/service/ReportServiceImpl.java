
package personal_finance_manager_backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.dto.ReportResponse;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.repository.ReportRepository;
import personal_finance_manager_backend.repository.ReportRepository.CategoryTotal;
import personal_finance_manager_backend.repository.ReportRepository.FinancialTotals;
import personal_finance_manager_backend.repository.ReportRepository.MonthlyTotals;

@Service
public class ReportServiceImpl implements ReportService {

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100");

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private final ReportRepository reportRepository;
    private final BudgetService budgetService;
    private final Clock clock;

    public ReportServiceImpl(
            ReportRepository reportRepository,
            BudgetService budgetService,
            Clock clock) {

        this.reportRepository = reportRepository;
        this.budgetService = budgetService;
        this.clock = clock;
    }

    @Override
    public ReportResponse getReportSummary(Long userId, int months) {

        validateMonths(months);

        // Determine the current and previous reporting periods.
        YearMonth currentMonth = YearMonth.now(clock);

        LocalDate startDate = currentMonth
                .minusMonths(months - 1L)
                .atDay(1);

        LocalDate endDate = currentMonth
                .plusMonths(1)
                .atDay(1);

        LocalDate previousStartDate = startDate.minusMonths(months);

        // Retrieve financial totals for the selected period.
        FinancialTotals totals = reportRepository.getTotals(
                userId, startDate, endDate);

        BigDecimal totalIncome = totals.totalIncome();
        BigDecimal totalExpenses = totals.totalExpenses();

        BigDecimal netSavings = totalIncome.subtract(totalExpenses);

        double savingsRate = calculatePercentage(
                netSavings, totalIncome);

        BigDecimal avgMonthlySpend = totalExpenses.divide(
                BigDecimal.valueOf(months),
                2,
                RoundingMode.HALF_UP
        );

        // Retrieve totals for the preceding period.
        FinancialTotals previousTotals = reportRepository.getTotals(
                userId,
                previousStartDate,
                startDate
        );

        ReportResponse.Changes changes =
                new ReportResponse.Changes(
                        calculateChange(
                                totalIncome,
                                previousTotals.totalIncome()
                        ),
                        calculateChange(
                                totalExpenses,
                                previousTotals.totalExpenses()
                        )
                );

        // Retrieve monthly income and expenses.
        List<ReportResponse.MonthlySummary> monthly =
                reportRepository.getMonthlySummary(
                                userId, startDate, endDate
                        )
                        .stream()
                        .map(item -> new ReportResponse.MonthlySummary(
                                item.period().toString(),
                                item.income(),
                                item.expenses()
                        ))
                        .toList();

        // Calculate the selected period's expense breakdown.
        List<CategoryTotal> categoryTotals =
                reportRepository.getExpenseBreakdown(
                        userId, startDate, endDate
                );

        List<ReportResponse.CategoryBreakdown> categoryBreakdown =
                mapCategoryBreakdown(
                        categoryTotals,
                        totalExpenses
                );

        // Retrieve the current month's expense breakdown.
        List<CategoryTotal> currentMonthTotals =
                reportRepository.getExpenseBreakdown(
                        userId,
                        currentMonth.atDay(1),
                        currentMonth.plusMonths(1).atDay(1)
                );

        BigDecimal currentMonthExpenses = currentMonthTotals.stream()
                .map(CategoryTotal::amount)
                .reduce(ZERO, BigDecimal::add);

        List<ReportResponse.CategoryBreakdown> currentMonthBreakdown =
                mapCategoryBreakdown(
                        currentMonthTotals,
                        currentMonthExpenses
                );

        // Calculate the total budget limit for the current month.
        List<Budget> budgets = budgetService.getBudgets(userId, null);

        BigDecimal monthlyBudget = budgets.isEmpty()
                ? null
                : budgets.stream()
                .map(Budget::getLimitAmount)
                .reduce(ZERO, BigDecimal::add);

        return new ReportResponse(
                months,
                totalIncome,
                totalExpenses,
                netSavings,
                savingsRate,
                avgMonthlySpend,
                monthlyBudget,
                changes,
                monthly,
                currentMonthBreakdown,
                categoryBreakdown
        );
    }

    @Override
    public String exportReportCsv(Long userId, int months) {

        ReportResponse report = getReportSummary(userId, months);

        StringBuilder csv = new StringBuilder();

        csv.append("Month,Income,Expenses,Net Savings\n");

        for (ReportResponse.MonthlySummary item : report.monthly()) {

            BigDecimal monthlySavings =
                    item.income().subtract(item.expenses());

            csv.append(item.period()).append(",")
                    .append(item.income().toPlainString()).append(",")
                    .append(item.expenses().toPlainString()).append(",")
                    .append(monthlySavings.toPlainString())
                    .append("\n");
        }

        csv.append("\nTotal Income,")
                .append(report.totalIncome().toPlainString())
                .append("\n");

        csv.append("Total Expenses,")
                .append(report.totalExpenses().toPlainString())
                .append("\n");

        csv.append("Net Savings,")
                .append(report.netSavings().toPlainString())
                .append("\n");

        csv.append("Savings Rate,")
                .append(report.savingsRate())
                .append("%\n");

        return csv.toString();
    }

    private List<ReportResponse.CategoryBreakdown> mapCategoryBreakdown(
            List<CategoryTotal> categories,
            BigDecimal totalExpenses) {

        return categories.stream()
                .map(category -> new ReportResponse.CategoryBreakdown(
                        category.categoryName(),
                        category.amount(),
                        calculatePercentage(
                                category.amount(),
                                totalExpenses
                        )
                ))
                .toList();
    }

    private double calculatePercentage(
            BigDecimal amount,
            BigDecimal total) {

        if (total == null || total.signum() <= 0) {
            return 0;
        }

        return amount.multiply(ONE_HUNDRED)
                .divide(total, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private double calculateChange(
            BigDecimal current,
            BigDecimal previous) {

        if (previous == null || previous.signum() == 0) {
            return 0;
        }

        return current.subtract(previous)
                .multiply(ONE_HUNDRED)
                .divide(previous, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private void validateMonths(int months) {

        if (months != 3 && months != 6 && months != 12) {
            throw new BusinessRuleException(
                    "months",
                    "Choose a reporting period of 3, 6 or 12 months."
            );
        }
    }
}
