package personal_finance_manager_backend.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.UserProfile;

@Repository
public class JdbcUserProfileRepository implements UserProfileRepository {

    private static final String SELECT_PROFILE = """
            SELECT id, full_name, email, phone, country, currency_preference, language,
                   week_start, compact_numbers, budget_alerts, goal_reminders, created_at
            FROM users
            WHERE id = ?
            """;

    /**
     * Tables that hold a user's own rows, in a safe order:
     * transactions and budgets point to categories, so they go first.
     * Savings contributions go with their goals (ON DELETE CASCADE).
     * A table is skipped if it has no user_id column, so this works
     * whatever stage the other modules are at.
     */
    private static final List<String> OWNED_TABLES = List.of(
            "transactions",
            "budgets",
            "savings_goals",
            "password_reset_tokens",
            "categories"
    );

    private final JdbcTemplate jdbcTemplate;

    public JdbcUserProfileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<UserProfile> findById(Long userId) {
        return jdbcTemplate.query(SELECT_PROFILE, (rs, rowNum) -> mapProfile(rs), userId)
                .stream()
                .findFirst();
    }

    @Override
    public void update(UserProfile profile) {
        jdbcTemplate.update("""
                UPDATE users
                SET full_name = ?, phone = ?, country = ?, currency_preference = ?, language = ?,
                    week_start = ?, compact_numbers = ?, budget_alerts = ?, goal_reminders = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                profile.getFullName(),
                profile.getPhone(),
                profile.getCountry(),
                profile.getCurrency(),
                profile.getLanguage(),
                profile.getWeekStart(),
                profile.isCompactNumbers(),
                profile.isBudgetAlerts(),
                profile.isGoalReminders(),
                profile.getId());
    }

    @Override
    public Optional<String> findPasswordHash(Long userId) {
        return jdbcTemplate.queryForList("SELECT password_hash FROM users WHERE id = ?", String.class, userId)
                .stream()
                .findFirst();
    }

    @Override
    public void updatePasswordHash(Long userId, String passwordHash) {
        jdbcTemplate.update(
                "UPDATE users SET password_hash = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                passwordHash, userId);
    }

    @Override
    public boolean deleteWithData(Long userId) {
        for (String table : OWNED_TABLES) {
            if (hasUserIdColumn(table)) {
                // table comes from the fixed list above, never from the request
                jdbcTemplate.update("DELETE FROM " + table + " WHERE user_id = ?", userId);
            }
        }
        return jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId) == 1;
    }

    private boolean hasUserIdColumn(String table) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM information_schema.columns
                WHERE LOWER(table_name) = ? AND LOWER(column_name) = 'user_id'
                """, Integer.class, table);
        return count != null && count > 0;
    }

    private UserProfile mapProfile(ResultSet rs) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new UserProfile(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("country"),
                rs.getString("currency_preference"),
                rs.getString("language"),
                rs.getString("week_start"),
                rs.getBoolean("compact_numbers"),
                rs.getBoolean("budget_alerts"),
                rs.getBoolean("goal_reminders"),
                createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }
}
