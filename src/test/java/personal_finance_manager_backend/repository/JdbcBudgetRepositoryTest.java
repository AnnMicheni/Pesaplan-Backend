package personal_finance_manager_backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;

/**
 * Runs the real SQL against the in-memory H2 database (PostgreSQL mode)
 * built by the Flyway migrations, including the built-in categories from V7.
 * Each test is rolled back afterwards.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcBudgetRepository.class, JdbcSpendingQuery.class, JdbcCategoryRepository.class})
class JdbcBudgetRepositoryTest {

    private static final YearMonth DECEMBER = YearMonth.of(2026, 12);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BudgetRepository budgetRepository;

    @Autowired
    private SpendingQuery spendingQuery;

    @Autowired
    private CategoryRepository categoryRepository;

    private Long ann;
    private Long ben;
    private Long food;
    private Long transport;

    @BeforeEach
    void setUp() {
        ann = insertUser("ann@test.com");
        ben = insertUser("ben@test.com");
        food = builtIn("Food & groceries", "EXPENSE");
        transport = builtIn("Transport", "EXPENSE");
    }

    private Long insertUser(String email) {
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, currency_preference) VALUES (?, ?, ?, ?)",
                "Test User", email, "hash", "KES");
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private Long builtIn(String name, String type) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM categories WHERE user_id IS NULL AND name = ? AND type = ?", Long.class, name, type);
    }

    /** A transaction saved the new way: with category_id (and the text, which is still required). */
    private void transaction(Long userId, String type, String amount, Long categoryId, String text, LocalDate date) {
        jdbcTemplate.update(
                "INSERT INTO transactions (user_id, type, amount, category, category_id, transaction_date) VALUES (?, ?, ?, ?, ?, ?)",
                userId, type, new BigDecimal(amount), text, categoryId, date);
    }

    /** A transaction saved the old way: text only, no category_id. */
    private void oldTransaction(Long userId, String amount, String text, LocalDate date) {
        jdbcTemplate.update(
                "INSERT INTO transactions (user_id, type, amount, category, transaction_date) VALUES (?, 'EXPENSE', ?, ?, ?)",
                userId, new BigDecimal(amount), text, date);
    }

    private Budget save(Long userId, Long categoryId, String limit, YearMonth period) {
        return budgetRepository.save(new Budget(userId, categoryId, null, new BigDecimal(limit), period));
    }

    // ---------- BudgetRepository ----------

    @Test
    void save_assignsIdAndLoadsCategoryName() {
        Budget budget = save(ann, food, "15000", DECEMBER);

        Budget loaded = budgetRepository.findByIdAndUserId(budget.getId(), ann).orElseThrow();
        assertThat(loaded.getCategoryId()).isEqualTo(food);
        assertThat(loaded.getCategoryName()).isEqualTo("Food & groceries");
        assertThat(loaded.getLimitAmount()).isEqualByComparingTo("15000");
        assertThat(loaded.getPeriod()).isEqualTo(DECEMBER);
    }

    @Test
    void findAllByUserIdAndPeriod_onlyThatUserAndMonth_sortedByName() {
        save(ann, transport, "8000", DECEMBER);
        save(ann, food, "15000", DECEMBER);
        save(ann, food, "12000", YearMonth.of(2026, 11));
        save(ben, food, "9000", DECEMBER);

        assertThat(budgetRepository.findAllByUserIdAndPeriod(ann, DECEMBER))
                .extracting(Budget::getCategoryName)
                .containsExactly("Food & groceries", "Transport");
    }

    @Test
    void findByIdAndUserId_budgetOfAnotherUser_isEmpty() {
        Budget bens = save(ben, food, "9000", DECEMBER);

        assertThat(budgetRepository.findByIdAndUserId(bens.getId(), ann)).isEmpty();
    }

    @Test
    void existsByUserIdAndCategoryIdAndPeriod() {
        save(ann, food, "15000", DECEMBER);

        assertThat(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(ann, food, DECEMBER)).isTrue();
        assertThat(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(ann, food, YearMonth.of(2027, 1))).isFalse();
        assertThat(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(ann, transport, DECEMBER)).isFalse();
        assertThat(budgetRepository.existsByUserIdAndCategoryIdAndPeriod(ben, food, DECEMBER)).isFalse();
    }

    @Test
    void updateLimit_changesTheLimit() {
        Budget budget = save(ann, food, "15000", DECEMBER);
        budget.setLimitAmount(new BigDecimal("18000"));

        budgetRepository.updateLimit(budget);

        assertThat(budgetRepository.findByIdAndUserId(budget.getId(), ann).orElseThrow().getLimitAmount())
                .isEqualByComparingTo("18000");
    }

    @Test
    void deleteByIdAndUserId_onlyDeletesOwnBudget() {
        Budget bens = save(ben, food, "9000", DECEMBER);
        Budget anns = save(ann, food, "15000", DECEMBER);

        assertThat(budgetRepository.deleteByIdAndUserId(bens.getId(), ann)).isFalse();
        assertThat(budgetRepository.deleteByIdAndUserId(anns.getId(), ann)).isTrue();
        assertThat(budgetRepository.findByIdAndUserId(bens.getId(), ben)).isPresent();
        assertThat(budgetRepository.findByIdAndUserId(anns.getId(), ann)).isEmpty();
    }

    // ---------- SpendingQuery ----------

    @Test
    void totalExpenses_sumsOnlyMatchingExpensesInTheMonth() {
        transaction(ann, "EXPENSE", "1000", food, "Food & groceries", LocalDate.of(2026, 12, 1));
        transaction(ann, "EXPENSE", "2500.50", food, "Food & groceries", LocalDate.of(2026, 12, 31));
        transaction(ann, "EXPENSE", "9999", food, "Food & groceries", LocalDate.of(2026, 11, 30));    // previous month
        transaction(ann, "EXPENSE", "9999", food, "Food & groceries", LocalDate.of(2027, 1, 1));      // next month
        transaction(ann, "EXPENSE", "700", transport, "Transport", LocalDate.of(2026, 12, 5));        // other category
        transaction(ben, "EXPENSE", "4000", food, "Food & groceries", LocalDate.of(2026, 12, 10));    // other user

        assertThat(spendingQuery.totalExpenses(ann, food, DECEMBER)).isEqualByComparingTo("3500.50");
    }

    @Test
    void totalExpenses_alsoCountsOldTextOnlyTransactionsByName() {
        transaction(ann, "EXPENSE", "1000", food, "Food & groceries", LocalDate.of(2026, 12, 1));
        oldTransaction(ann, "250", " food & GROCERIES ", LocalDate.of(2026, 12, 6));
        oldTransaction(ann, "999", "Transport", LocalDate.of(2026, 12, 6));

        assertThat(spendingQuery.totalExpenses(ann, food, DECEMBER)).isEqualByComparingTo("1250");
    }

    @Test
    void totalExpenses_nothingSpent_isZero() {
        assertThat(spendingQuery.totalExpenses(ann, food, DECEMBER)).isEqualByComparingTo("0");
    }

    // ---------- CategoryRepository ----------

    @Test
    void categories_builtInsFirstThenOwn_neverOtherUsers() {
        jdbcTemplate.update("INSERT INTO categories (user_id, name, type) VALUES (?, 'Pets', 'EXPENSE')", ann);
        jdbcTemplate.update("INSERT INTO categories (user_id, name, type) VALUES (?, 'Ben only', 'EXPENSE')", ben);

        var expenses = categoryRepository.findAvailableToUser(ann, TransactionType.EXPENSE);

        assertThat(expenses).extracting(Category::getName)
                .contains("Food & groceries", "Transport", "Pets")
                .doesNotContain("Ben only", "Salary");
        assertThat(expenses.get(0).isBuiltIn()).isTrue();
        assertThat(expenses.get(expenses.size() - 1).getName()).isEqualTo("Pets");
        assertThat(expenses.get(expenses.size() - 1).getUserId()).isEqualTo(ann);
    }

    @Test
    void categories_noType_includesIncome() {
        assertThat(categoryRepository.findAvailableToUser(ann, null))
                .extracting(Category::getName)
                .contains("Salary", "Food & groceries");
    }

    @Test
    void findAvailableById_otherUsersCategory_isEmpty() {
        jdbcTemplate.update("INSERT INTO categories (user_id, name, type) VALUES (?, 'Ben only', 'EXPENSE')", ben);
        Long bensCategory = jdbcTemplate.queryForObject(
                "SELECT id FROM categories WHERE name = 'Ben only'", Long.class);

        assertThat(categoryRepository.findAvailableById(bensCategory, ann)).isEmpty();
        assertThat(categoryRepository.findAvailableById(bensCategory, ben)).isPresent();
        assertThat(categoryRepository.findAvailableById(food, ann)).isPresent();
    }
}
