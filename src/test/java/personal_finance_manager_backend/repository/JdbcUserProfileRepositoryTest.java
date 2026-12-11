package personal_finance_manager_backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import personal_finance_manager_backend.model.UserProfile;

/**
 * Runs the real SQL against the in-memory H2 database built by the Flyway migrations,
 * including the new V8 columns. Each test is rolled back afterwards.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JdbcUserProfileRepository.class)
class JdbcUserProfileRepositoryTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserProfileRepository repository;

    private Long grace;
    private Long ben;

    @BeforeEach
    void setUp() {
        grace = insertUser("Grace Njoroge", "grace@test.com");
        ben = insertUser("Ben Otieno", "ben@test.com");
    }

    private Long insertUser(String name, String email) {
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, currency_preference) VALUES (?, ?, ?, ?)",
                name, email, "hash", "KES");
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private int count(String sql, Object... args) {
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return count == null ? 0 : count;
    }

    @Test
    void findById_existingUserGetsTheV8Defaults() {
        UserProfile profile = repository.findById(grace).orElseThrow();

        assertThat(profile.getFirstName()).isEqualTo("Grace");
        assertThat(profile.getLastName()).isEqualTo("Njoroge");
        assertThat(profile.getEmail()).isEqualTo("grace@test.com");
        assertThat(profile.getCurrency()).isEqualTo("KES");
        assertThat(profile.getLanguage()).isEqualTo("en");
        assertThat(profile.getWeekStart()).isEqualTo("MONDAY");
        assertThat(profile.isCompactNumbers()).isFalse();
        assertThat(profile.isBudgetAlerts()).isTrue();
        assertThat(profile.isGoalReminders()).isTrue();
        assertThat(profile.getMemberSince()).isNotNull();
    }

    @Test
    void findById_unknownUser_isEmpty() {
        assertThat(repository.findById(999_999L)).isEmpty();
    }

    @Test
    void update_savesDetailsAndPreferences() {
        UserProfile profile = repository.findById(grace).orElseThrow();
        profile.changeDetails("Grace", "Wanjiru", "+254 712 345 678", "Kenya", "USD");
        profile.changePreferences("sw", null, "SUNDAY", true, false, false);

        repository.update(profile);

        UserProfile reloaded = repository.findById(grace).orElseThrow();
        assertThat(reloaded.getFullName()).isEqualTo("Grace Wanjiru");
        assertThat(reloaded.getPhone()).isEqualTo("+254 712 345 678");
        assertThat(reloaded.getCountry()).isEqualTo("Kenya");
        assertThat(reloaded.getCurrency()).isEqualTo("USD");
        assertThat(reloaded.getLanguage()).isEqualTo("sw");
        assertThat(reloaded.getWeekStart()).isEqualTo("SUNDAY");
        assertThat(reloaded.isCompactNumbers()).isTrue();
        assertThat(reloaded.isBudgetAlerts()).isFalse();
        assertThat(reloaded.isGoalReminders()).isFalse();

        // Ben is untouched
        assertThat(repository.findById(ben).orElseThrow().getCurrency()).isEqualTo("KES");
    }

    @Test
    void passwordHash_readAndUpdate() {
        assertThat(repository.findPasswordHash(grace)).contains("hash");

        repository.updatePasswordHash(grace, "new-hash");

        assertThat(repository.findPasswordHash(grace)).contains("new-hash");
        assertThat(repository.findPasswordHash(ben)).contains("hash");
    }

    @Test
    void deleteWithData_removesTheUserAndTheirRowsOnly() {
        Long food = jdbcTemplate.queryForObject(
                "SELECT id FROM categories WHERE user_id IS NULL AND name = 'Food & groceries' AND type = 'EXPENSE'",
                Long.class);

        for (Long user : new Long[] {grace, ben}) {
            jdbcTemplate.update(
                    "INSERT INTO categories (user_id, name, type) VALUES (?, 'Chama', 'EXPENSE')", user);
            Long chama = jdbcTemplate.queryForObject(
                    "SELECT id FROM categories WHERE user_id = ? AND name = 'Chama'", Long.class, user);
            jdbcTemplate.update(
                    "INSERT INTO transactions (user_id, type, amount, category, category_id, transaction_date) VALUES (?, 'EXPENSE', ?, 'Chama', ?, ?)",
                    user, new BigDecimal("500"), chama, LocalDate.of(2026, 12, 5));
            jdbcTemplate.update(
                    "INSERT INTO budgets (user_id, category_id, limit_amount, period_start) VALUES (?, ?, ?, ?)",
                    user, chama, new BigDecimal("2000"), LocalDate.of(2026, 12, 1));
            jdbcTemplate.update(
                    "INSERT INTO budgets (user_id, category_id, limit_amount, period_start) VALUES (?, ?, ?, ?)",
                    user, food, new BigDecimal("15000"), LocalDate.of(2026, 12, 1));
            jdbcTemplate.update(
                    "INSERT INTO savings_goals (user_id, name, target_amount, target_date) VALUES (?, 'Laptop', ?, ?)",
                    user, new BigDecimal("80000"), LocalDate.of(2027, 6, 1));
        }

        assertThat(repository.deleteWithData(grace)).isTrue();

        assertThat(repository.findById(grace)).isEmpty();
        assertThat(count("SELECT COUNT(*) FROM transactions WHERE user_id = ?", grace)).isZero();
        assertThat(count("SELECT COUNT(*) FROM budgets WHERE user_id = ?", grace)).isZero();
        assertThat(count("SELECT COUNT(*) FROM savings_goals WHERE user_id = ?", grace)).isZero();
        assertThat(count("SELECT COUNT(*) FROM categories WHERE user_id = ?", grace)).isZero();

        // Ben's data and the built-in categories stay
        assertThat(repository.findById(ben)).isPresent();
        assertThat(count("SELECT COUNT(*) FROM transactions WHERE user_id = ?", ben)).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM budgets WHERE user_id = ?", ben)).isEqualTo(2);
        assertThat(count("SELECT COUNT(*) FROM savings_goals WHERE user_id = ?", ben)).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM categories WHERE id = ?", food)).isEqualTo(1);
    }

    @Test
    void deleteWithData_unknownUser_returnsFalse() {
        assertThat(repository.deleteWithData(999_999L)).isFalse();
    }
}
