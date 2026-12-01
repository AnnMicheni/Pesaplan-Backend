package personal_finance_manager_backend.repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.SavingsGoal;

@Repository
public class JdbcSavingsGoalRepository implements SavingsGoalRepository {

    // Every goal is loaded together with the total of its contributions
    private static final String SELECT_WITH_TOTAL = """
            SELECT g.id, g.user_id, g.name, g.target_amount, g.target_date, g.created_at,
                   COALESCE(SUM(c.amount), 0) AS current_amount
            FROM savings_goals g
            LEFT JOIN savings_contributions c ON c.goal_id = g.id
            """;

    private static final String GROUP_BY = """
            GROUP BY g.id, g.user_id, g.name, g.target_amount, g.target_date, g.created_at
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcSavingsGoalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<SavingsGoal> findAllByUserId(Long userId) {
        String sql = SELECT_WITH_TOTAL
                + "WHERE g.user_id = ?\n"
                + GROUP_BY
                + "ORDER BY g.target_date, g.id";

        return jdbcTemplate.query(sql, goalRowMapper, userId);
    }

    @Override
    public Optional<SavingsGoal> findByIdAndUserId(Long goalId, Long userId) {
        String sql = SELECT_WITH_TOTAL
                + "WHERE g.id = ? AND g.user_id = ?\n"
                + GROUP_BY;

        return jdbcTemplate.query(sql, goalRowMapper, goalId, userId)
                .stream()
                .findFirst();
    }

    @Override
    public SavingsGoal save(SavingsGoal goal) {
        String sql = """
                INSERT INTO savings_goals (user_id, name, target_amount, target_date)
                VALUES (?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"});
            statement.setLong(1, goal.getUserId());
            statement.setString(2, goal.getName());
            statement.setBigDecimal(3, goal.getTargetAmount());
            statement.setObject(4, goal.getTargetDate());
            return statement;
        }, keyHolder);

        goal.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        goal.setCurrentAmount(BigDecimal.ZERO);
        return goal;
    }

    @Override
    public void update(SavingsGoal goal) {
        String sql = """
                UPDATE savings_goals
                SET name = ?, target_amount = ?, target_date = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND user_id = ?
                """;

        jdbcTemplate.update(
                sql,
                goal.getName(),
                goal.getTargetAmount(),
                goal.getTargetDate(),
                goal.getId(),
                goal.getUserId()
        );
    }

    @Override
    public boolean deleteByIdAndUserId(Long goalId, Long userId) {
        // Contributions are removed by ON DELETE CASCADE in the database
        int rows = jdbcTemplate.update(
                "DELETE FROM savings_goals WHERE id = ? AND user_id = ?",
                goalId,
                userId
        );
        return rows > 0;
    }

    // Convert a database row into a SavingsGoal
    private final RowMapper<SavingsGoal> goalRowMapper = (ResultSet rs, int rowNum) -> {

        SavingsGoal goal = new SavingsGoal();

        goal.setId(rs.getLong("id"));
        goal.setUserId(rs.getLong("user_id"));
        goal.setName(rs.getString("name"));
        goal.setTargetAmount(rs.getBigDecimal("target_amount"));
        goal.setTargetDate(rs.getDate("target_date").toLocalDate());
        goal.setCurrentAmount(rs.getBigDecimal("current_amount"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            goal.setCreatedAt(createdAt.toLocalDateTime());
        }

        return goal;
    };
}
