
package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcReportRepository implements ReportRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcReportRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public FinancialTotals getTotals(
            Long userId,
            LocalDate startDate,
            LocalDate endDate) {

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
                    AND transaction_date >= ?
                    AND transaction_date < ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new FinancialTotals(
                        rs.getBigDecimal("total_income"),
                        rs.getBigDecimal("total_expenses")
                ),
                userId,
                startDate,
                endDate
        );
    }

    @Override
    public List<MonthlyTotals> getMonthlySummary(
            Long userId,
            LocalDate startDate,
            LocalDate endDate) {

        String sql = """
                WITH months AS (
                    SELECT generate_series(
                        date_trunc('month', CAST(? AS date)),
                        date_trunc(
                            'month',
                            CAST(? AS date) - INTERVAL '1 day'
                        ),
                        INTERVAL '1 month'
                    )::date AS month_start
                )
                SELECT
                    m.month_start,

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
                    AND t.transaction_date >= m.month_start
                    AND t.transaction_date <
                        (m.month_start + INTERVAL '1 month')

                GROUP BY m.month_start
                ORDER BY m.month_start
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new MonthlyTotals(
                        YearMonth.from(
                                rs.getObject("month_start", LocalDate.class)
                        ),
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expenses")
                ),
                startDate,
                endDate,
                userId
        );
    }

    @Override
    public List<CategoryTotal> getExpenseBreakdown(
            Long userId,
            LocalDate startDate,
            LocalDate endDate) {

        String sql = """
                SELECT
                    category,
                    COALESCE(SUM(amount), 0) AS total

                FROM transactions

                WHERE user_id = ?
                    AND type = 'EXPENSE'
                    AND transaction_date >= ?
                    AND transaction_date < ?

                GROUP BY category
                ORDER BY total DESC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new CategoryTotal(
                        rs.getString("category"),
                        rs.getBigDecimal("total")
                ),
                userId,
                startDate,
                endDate
        );
    }
}
