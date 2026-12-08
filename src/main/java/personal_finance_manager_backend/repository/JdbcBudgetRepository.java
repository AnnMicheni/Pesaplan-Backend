package personal_finance_manager_backend.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.Budget;

@Repository
public class JdbcBudgetRepository implements BudgetRepository {

    // The category name comes from the categories table
    private static final String SELECT = """
            SELECT b.id, b.user_id, b.category_id, c.name AS category_name,
                   b.limit_amount, b.period_start
            FROM budgets b
            JOIN categories c ON c.id = b.category_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcBudgetRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Budget> findAllByUserIdAndPeriod(Long userId, YearMonth period) {
        return jdbcTemplate.query(
                SELECT + "WHERE b.user_id = ? AND b.period_start = ? ORDER BY c.name",
                budgetRowMapper,
                userId,
                period.atDay(1)
        );
    }

    @Override
    public Optional<Budget> findByIdAndUserId(Long budgetId, Long userId) {
        return jdbcTemplate.query(
                        SELECT + "WHERE b.id = ? AND b.user_id = ?",
                        budgetRowMapper,
                        budgetId,
                        userId)
                .stream()
                .findFirst();
    }

    @Override
    public boolean existsByUserIdAndCategoryIdAndPeriod(Long userId, Long categoryId, YearMonth period) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM budgets WHERE user_id = ? AND category_id = ? AND period_start = ?",
                Integer.class,
                userId,
                categoryId,
                period.atDay(1)
        );
        return count != null && count > 0;
    }

    @Override
    public Budget save(Budget budget) {
        String sql = """
                INSERT INTO budgets (user_id, category_id, limit_amount, period_start)
                VALUES (?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"});
            statement.setLong(1, budget.getUserId());
            statement.setLong(2, budget.getCategoryId());
            statement.setBigDecimal(3, budget.getLimitAmount());
            statement.setObject(4, budget.getPeriod().atDay(1));
            return statement;
        }, keyHolder);

        budget.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        return budget;
    }

    @Override
    public void updateLimit(Budget budget) {
        jdbcTemplate.update(
                """
                UPDATE budgets
                SET limit_amount = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND user_id = ?
                """,
                budget.getLimitAmount(),
                budget.getId(),
                budget.getUserId()
        );
    }

    @Override
    public boolean deleteByIdAndUserId(Long budgetId, Long userId) {
        int rows = jdbcTemplate.update(
                "DELETE FROM budgets WHERE id = ? AND user_id = ?",
                budgetId,
                userId
        );
        return rows > 0;
    }

    // Convert a database row into a Budget
    private final RowMapper<Budget> budgetRowMapper = (ResultSet rs, int rowNum) -> {

        Budget budget = new Budget();

        budget.setId(rs.getLong("id"));
        budget.setUserId(rs.getLong("user_id"));
        budget.setCategoryId(rs.getLong("category_id"));
        budget.setCategoryName(rs.getString("category_name"));
        budget.setLimitAmount(rs.getBigDecimal("limit_amount"));
        budget.setPeriod(YearMonth.from(rs.getDate("period_start").toLocalDate()));

        return budget;
    };
}
