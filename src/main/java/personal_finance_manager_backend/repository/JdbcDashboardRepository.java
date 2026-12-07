
package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.dto.DashboardResponse;

@Repository
public class JdbcDashboardRepository implements DashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcDashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 1. Retrieve total income, expenses and balance.
    @Override
    public FinancialTotals getFinancialTotals(Long userId) {

        String sql = """
                SELECT
                    COALESCE(SUM(CASE
                        WHEN type = 'INCOME' THEN amount
                        ELSE 0
                    END), 0) AS total_income,

                    COALESCE(SUM(CASE
                        WHEN type = 'EXPENSE' THEN amount
                        ELSE 0
                    END), 0) AS total_expenses

                FROM transactions
                WHERE user_id = ?
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {

            BigDecimal income = rs.getBigDecimal("total_income");
            BigDecimal expenses = rs.getBigDecimal("total_expenses");

            return new FinancialTotals(
                    income,
                    expenses,
                    income.subtract(expenses)
            );

        }, userId);
    }

    // 2. Retrieve monthly income and expenses for the last six months.
    @Override
    public List<DashboardResponse.MonthlySummary> getMonthlySummary(
            Long userId) {

        String sql = """
                WITH months AS (
                    SELECT generate_series(
                        date_trunc('month', CURRENT_DATE) - INTERVAL '5 months',
                        date_trunc('month', CURRENT_DATE),
                        INTERVAL '1 month'
                    ) AS month_start
                )
                SELECT
                    TO_CHAR(m.month_start, 'Mon YYYY') AS month,

                    COALESCE(SUM(CASE
                        WHEN t.type = 'INCOME' THEN t.amount
                        ELSE 0
                    END), 0) AS income,

                    COALESCE(SUM(CASE
                        WHEN t.type = 'EXPENSE' THEN t.amount
                        ELSE 0
                    END), 0) AS expenses

                FROM months m
                LEFT JOIN transactions t
                    ON t.user_id = ?
                    AND date_trunc('month', t.transaction_date) = m.month_start

                GROUP BY m.month_start
                ORDER BY m.month_start
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new DashboardResponse.MonthlySummary(
                        rs.getString("month"),
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expenses")
                ), userId);
    }

    // 3. Retrieve expense totals grouped by category for the current month.
    @Override
    public List<DashboardResponse.CategoryBreakdown> getExpenseBreakdown(
            Long userId) {

        String sql = """
                SELECT
                    category,
                    COALESCE(SUM(amount), 0) AS total

                FROM transactions

                WHERE user_id = ?
                    AND type = 'EXPENSE'
                    AND transaction_date >=
                        date_trunc('month', CURRENT_DATE)::date
                    AND transaction_date <
                        (date_trunc('month', CURRENT_DATE)
                        + INTERVAL '1 month')::date

                GROUP BY category
                ORDER BY total DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new DashboardResponse.CategoryBreakdown(
                        rs.getString("category"),
                        rs.getBigDecimal("total")
                ), userId);
    }

    // 4. Retrieve the five most recent transactions.
    @Override
    public List<DashboardResponse.RecentTransaction> getRecentTransactions(
            Long userId) {

        String sql = """
                SELECT
                    id,
                    type,
                    description,
                    category,
                    amount,
                    transaction_date

                FROM transactions

                WHERE user_id = ?

                ORDER BY transaction_date DESC, id DESC

                LIMIT 5
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new DashboardResponse.RecentTransaction(
                        rs.getLong("id"),
                        rs.getString("type"),
                        rs.getString("description"),
                        rs.getString("category"),
                        rs.getBigDecimal("amount"),
                        rs.getObject(
                                "transaction_date",
                                java.time.LocalDate.class
                        )
                ), userId);
    }
}
