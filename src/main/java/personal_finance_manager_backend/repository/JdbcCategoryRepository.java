package personal_finance_manager_backend.repository;

import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;

@Repository
public class JdbcCategoryRepository implements CategoryRepository {

    private static final String SELECT = """
            SELECT id, user_id, name, type
            FROM categories
            WHERE (user_id IS NULL OR user_id = ?)
            """;

    // Built-in categories first, then the user's own, each in the order they were created
    private static final String ORDER = " ORDER BY CASE WHEN user_id IS NULL THEN 0 ELSE 1 END, id";

    private final JdbcTemplate jdbcTemplate;

    public JdbcCategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Category> findAvailableToUser(Long userId, TransactionType type) {
        if (type == null) {
            return jdbcTemplate.query(SELECT + ORDER, categoryRowMapper, userId);
        }
        return jdbcTemplate.query(SELECT + "AND type = ?" + ORDER, categoryRowMapper, userId, type.name());
    }

    @Override
    public Optional<Category> findAvailableById(Long categoryId, Long userId) {
        return jdbcTemplate.query(SELECT + "AND id = ?", categoryRowMapper, userId, categoryId)
                .stream()
                .findFirst();
    }

    // Convert a database row into a Category
    private final RowMapper<Category> categoryRowMapper = (ResultSet rs, int rowNum) -> {

        // wasNull() must be called straight after reading user_id
        long ownerValue = rs.getLong("user_id");
        Long owner = rs.wasNull() ? null : ownerValue;

        return new Category(
                rs.getLong("id"),
                owner,
                rs.getString("name"),
                TransactionType.valueOf(rs.getString("type"))
        );
    };
}
