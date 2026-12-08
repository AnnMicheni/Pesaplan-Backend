package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.time.YearMonth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Adds up EXPENSE transactions from the transactions table. */
@Repository
public class JdbcSpendingQuery implements SpendingQuery {

    // TEMPORARY: until the transactions module saves category_id, new transactions
    // only have the category text. The second half of the OR matches those by name.
    // When the text column is dropped (a later migration), delete the "OR (...)" part.
    private static final String SQL = """
            SELECT COALESCE(SUM(t.amount), 0)
            FROM transactions t
            WHERE t.user_id = ?
              AND t.type = 'EXPENSE'
              AND t.transaction_date >= ?
              AND t.transaction_date < ?
              AND (t.category_id = ?
                   OR (t.category_id IS NULL
                       AND LOWER(TRIM(t.category)) = (SELECT LOWER(c.name) FROM categories c WHERE c.id = ?)))
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcSpendingQuery(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public BigDecimal totalExpenses(Long userId, Long categoryId, YearMonth period) {
        BigDecimal total = jdbcTemplate.queryForObject(
                SQL,
                BigDecimal.class,
                userId,
                period.atDay(1),
                period.plusMonths(1).atDay(1),
                categoryId,
                categoryId
        );
        return total == null ? BigDecimal.ZERO : total;
    }
}
