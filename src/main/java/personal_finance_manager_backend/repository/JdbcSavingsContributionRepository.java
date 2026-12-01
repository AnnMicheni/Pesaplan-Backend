package personal_finance_manager_backend.repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.SavingsContribution;

@Repository
public class JdbcSavingsContributionRepository implements SavingsContributionRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcSavingsContributionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public SavingsContribution save(SavingsContribution contribution) {
        String sql = """
                INSERT INTO savings_contributions (goal_id, amount, contribution_date, memo)
                VALUES (?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[] {"id"});
            statement.setLong(1, contribution.getGoalId());
            statement.setBigDecimal(2, contribution.getAmount());
            statement.setObject(3, contribution.getContributionDate());
            statement.setString(4, contribution.getMemo());
            return statement;
        }, keyHolder);

        contribution.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        return contribution;
    }

    @Override
    public List<SavingsContribution> findRecentByUserId(Long userId, int limit) {
        String sql = """
                SELECT c.id, c.goal_id, g.name AS goal_name, c.amount, c.contribution_date, c.memo
                FROM savings_contributions c
                JOIN savings_goals g ON g.id = c.goal_id
                WHERE g.user_id = ?
                ORDER BY c.contribution_date DESC, c.id DESC
                LIMIT ?
                """;

        return jdbcTemplate.query(sql, contributionRowMapper, userId, limit);
    }

    // Convert a database row into a SavingsContribution
    private final RowMapper<SavingsContribution> contributionRowMapper = (ResultSet rs, int rowNum) -> {

        SavingsContribution contribution = new SavingsContribution();

        contribution.setId(rs.getLong("id"));
        contribution.setGoalId(rs.getLong("goal_id"));
        contribution.setGoalName(rs.getString("goal_name"));
        contribution.setAmount(rs.getBigDecimal("amount"));
        contribution.setContributionDate(rs.getDate("contribution_date").toLocalDate());
        contribution.setMemo(rs.getString("memo"));

        return contribution;
    };
}
