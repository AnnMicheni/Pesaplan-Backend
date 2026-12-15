
package personal_finance_manager_backend.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import personal_finance_manager_backend.model.Expense;
import personal_finance_manager_backend.model.Income;
import personal_finance_manager_backend.model.Transaction;

@Repository
public class TransactionRepository {

    private final JdbcTemplate jdbcTemplate;

    public TransactionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // SAVE TRANSACTION
    public Transaction save(Transaction transaction) {
        String sql = """
                INSERT INTO transactions
                    (user_id, type, amount, category_id, category, description, transaction_date)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS);

            ps.setObject(1, transaction.getUserId());
            ps.setObject(2, transaction.getType());
            ps.setObject(3, transaction.getAmount());
            ps.setObject(4, transaction.getCategoryId());
            ps.setObject(5, transaction.getCategory());
            ps.setObject(6, transaction.getDescription());
            ps.setObject(7, transaction.getTransactionDate());

            return ps;
        }, keyHolder);

        Map<String, Object> keys = keyHolder.getKeys();
        Number generatedId = null;

        if (keys != null) {
            for (Map.Entry<String, Object> entry : keys.entrySet()) {
                if ("id".equalsIgnoreCase(entry.getKey())
                        && entry.getValue() instanceof Number) {
                    generatedId = (Number) entry.getValue();
                    break;
                }
            }
        }

        if (generatedId == null) {
            throw new IllegalStateException(
                    "Failed to retrieve saved transaction ID.");
        }

        return findByIdAndUserId(generatedId.longValue(), transaction.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                        "Saved transaction could not be retrieved."));
    }

    // FIND TRANSACTION BY ID AND USER ID
    public Optional<Transaction> findByIdAndUserId(Long id, Long userId) {
        String sql = """
                SELECT t.*,
                       COALESCE(c.name, t.category) AS category_name
                FROM transactions t
                LEFT JOIN categories c ON c.id = t.category_id
                WHERE t.id = ? AND t.user_id = ?
                """;

        List<Transaction> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapRow(rs),
                id,
                userId
        );

        return results.stream().findFirst();
    }

    // FIND ALL TRANSACTIONS WITH OPTIONAL FILTERS
    public List<Transaction> findAll(
            Long userId,
            String type,
            Long categoryId,
            LocalDate fromDate,
            LocalDate toDate) {

        StringBuilder sql = new StringBuilder("""
                SELECT t.*,
                       COALESCE(c.name, t.category) AS category_name
                FROM transactions t
                LEFT JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = ?
                """);

        List<Object> params = new java.util.ArrayList<>();
        params.add(userId);

        if (type != null && !type.isBlank()) {
            sql.append(" AND t.type = ?");
            params.add(type);
        }

        if (categoryId != null) {
            sql.append(" AND t.category_id = ?");
            params.add(categoryId);
        }

        if (fromDate != null) {
            sql.append(" AND t.transaction_date >= ?");
            params.add(fromDate);
        }

        if (toDate != null) {
            sql.append(" AND t.transaction_date <= ?");
            params.add(toDate);
        }

        sql.append(" ORDER BY t.transaction_date DESC, t.id DESC");

        return jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> mapRow(rs),
                params.toArray()
        );
    }

    // UPDATE TRANSACTION
    public boolean update(Long id, Long userId, Transaction transaction) {
        String sql = """
                UPDATE transactions
                SET type = ?,
                    amount = ?,
                    category_id = ?,
                    category = ?,
                    description = ?,
                    transaction_date = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND user_id = ?
                """;

        int rowsAffected = jdbcTemplate.update(
                sql,
                transaction.getType(),
                transaction.getAmount(),
                transaction.getCategoryId(),
                transaction.getCategory(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                id,
                userId
        );

        return rowsAffected > 0;
    }

    // DELETE TRANSACTION
    public boolean delete(Long id, Long userId) {
        String sql = """
                DELETE FROM transactions
                WHERE id = ? AND user_id = ?
                """;

        return jdbcTemplate.update(sql, id, userId) > 0;
    }

    // CALCULATE TOTALS PER CATEGORY
    public List<CategoryTotal> categoryTotals(
            Long userId,
            String type,
            LocalDate fromDate,
            LocalDate toDate) {

        StringBuilder sql = new StringBuilder("""
                SELECT COALESCE(c.name, t.category) AS category,
                       SUM(t.amount) AS total
                FROM transactions t
                LEFT JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = ?
                """);

        List<Object> params = new java.util.ArrayList<>();
        params.add(userId);

        if (type != null && !type.isBlank()) {
            sql.append(" AND t.type = ?");
            params.add(type);
        }

        if (fromDate != null) {
            sql.append(" AND t.transaction_date >= ?");
            params.add(fromDate);
        }

        if (toDate != null) {
            sql.append(" AND t.transaction_date <= ?");
            params.add(toDate);
        }

        sql.append("""
                GROUP BY COALESCE(c.name, t.category)
                ORDER BY category
                """);

        return jdbcTemplate.query(
                sql.toString(),
                (rs, rowNum) -> new CategoryTotal(
                        rs.getString("category"),
                        rs.getBigDecimal("total")
                ),
                params.toArray()
        );
    }

    // MAP DATABASE ROW TO TRANSACTION OBJECT
    private Transaction mapRow(java.sql.ResultSet rs)
            throws java.sql.SQLException {

        String transactionType = rs.getString("type");

        Transaction transaction;

        if ("INCOME".equalsIgnoreCase(transactionType)) {
            transaction = new Income();
        } else {
            transaction = new Expense();
        }

        transaction.setId(rs.getLong("id"));
        transaction.setUserId(rs.getLong("user_id"));
        transaction.setType(transactionType);
        transaction.setAmount(rs.getBigDecimal("amount"));

        long categoryId = rs.getLong("category_id");
        transaction.setCategoryId(rs.wasNull() ? null : categoryId);

        transaction.setCategory(rs.getString("category"));
        transaction.setCategoryName(rs.getString("category_name"));
        transaction.setDescription(rs.getString("description"));
        transaction.setTransactionDate(
                rs.getObject("transaction_date", LocalDate.class));

        java.sql.Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            transaction.setCreatedAt(createdAt.toLocalDateTime());
        }

        java.sql.Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            transaction.setUpdatedAt(updatedAt.toLocalDateTime());
        }

        return transaction;
    }

    // CATEGORY TOTAL RESPONSE
    public record CategoryTotal(String category, java.math.BigDecimal total) {
    }
}
