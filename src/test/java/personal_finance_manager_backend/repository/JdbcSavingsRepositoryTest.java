package personal_finance_manager_backend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.test.context.bean.override.mockito.MockitoBean;
import personal_finance_manager_backend.model.SavingsContribution;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.service.UserService;

/**
 * Runs the real SQL against an in-memory H2 database built from
 * src/test/resources/schema.sql. Each test is rolled back afterwards.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JdbcSavingsGoalRepository.class, JdbcSavingsContributionRepository.class})
class JdbcSavingsRepositoryTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private SavingsGoalRepository goalRepository;

    @Autowired
    private SavingsContributionRepository contributionRepository;

    private Long ann;
    private Long ben;

    @BeforeEach
    void createUsers() {
        ann = insertUser("ann@test.com");
        ben = insertUser("ben@test.com");
    }

    private Long insertUser(String email) {
        jdbcTemplate.update(
                "INSERT INTO users (full_name, email, password_hash, currency_preference) VALUES (?, ?, ?, ?)",
                "Test User", email, "hash", "KES");
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private SavingsGoal saveGoal(Long userId, String name, String target, LocalDate date) {
        return goalRepository.save(new SavingsGoal(userId, name, new BigDecimal(target), date));
    }

    private void contribute(SavingsGoal goal, String amount, LocalDate date) {
        contributionRepository.save(new SavingsContribution(goal.getId(), new BigDecimal(amount), date, "Test"));
    }

    @Test
    void save_assignsIdAndStartsAtZero() {
        SavingsGoal goal = saveGoal(ann, "Laptop", "120000", LocalDate.of(2027, 8, 1));

        assertThat(goal.getId()).isNotNull();
        SavingsGoal loaded = goalRepository.findByIdAndUserId(goal.getId(), ann).orElseThrow();
        assertThat(loaded.getName()).isEqualTo("Laptop");
        assertThat(loaded.getTargetAmount()).isEqualByComparingTo("120000");
        assertThat(loaded.getCurrentAmount()).isEqualByComparingTo("0");
    }

    @Test
    void findAllByUserId_sumsContributionsAndReturnsOnlyThatUsersGoals() {
        SavingsGoal fund = saveGoal(ann, "Emergency Fund", "100000", LocalDate.of(2027, 1, 31));
        saveGoal(ann, "Holiday", "80000", LocalDate.of(2027, 4, 30));
        saveGoal(ben, "Ben's car", "500000", LocalDate.of(2028, 1, 1));
        contribute(fund, "10000", LocalDate.of(2026, 10, 1));
        contribute(fund, "2500.50", LocalDate.of(2026, 11, 1));

        List<SavingsGoal> goals = goalRepository.findAllByUserId(ann);

        assertThat(goals).extracting(SavingsGoal::getName).containsExactly("Emergency Fund", "Holiday");
        assertThat(goals.get(0).getCurrentAmount()).isEqualByComparingTo("12500.50");
        assertThat(goals.get(1).getCurrentAmount()).isEqualByComparingTo("0");
    }

    @Test
    void findByIdAndUserId_goalOfAnotherUser_isEmpty() {
        SavingsGoal bensGoal = saveGoal(ben, "Ben's car", "500000", LocalDate.of(2028, 1, 1));

        assertThat(goalRepository.findByIdAndUserId(bensGoal.getId(), ann)).isEmpty();
    }

    @Test
    void update_changesNameTargetAndDate() {
        SavingsGoal goal = saveGoal(ann, "Laptop", "120000", LocalDate.of(2027, 8, 1));
        goal.setName("Gaming Laptop");
        goal.setTargetAmount(new BigDecimal("150000"));
        goal.setTargetDate(LocalDate.of(2027, 12, 1));

        goalRepository.update(goal);

        SavingsGoal loaded = goalRepository.findByIdAndUserId(goal.getId(), ann).orElseThrow();
        assertThat(loaded.getName()).isEqualTo("Gaming Laptop");
        assertThat(loaded.getTargetAmount()).isEqualByComparingTo("150000");
        assertThat(loaded.getTargetDate()).isEqualTo(LocalDate.of(2027, 12, 1));
    }

    @Test
    void deleteByIdAndUserId_removesGoalAndItsContributions() {
        SavingsGoal goal = saveGoal(ann, "Laptop", "120000", LocalDate.of(2027, 8, 1));
        contribute(goal, "5000", LocalDate.of(2026, 11, 1));

        boolean deleted = goalRepository.deleteByIdAndUserId(goal.getId(), ann);

        assertThat(deleted).isTrue();
        assertThat(goalRepository.findByIdAndUserId(goal.getId(), ann)).isEmpty();
        Integer left = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM savings_contributions WHERE goal_id = ?", Integer.class, goal.getId());
        assertThat(left).isZero();
    }

    @Test
    void deleteByIdAndUserId_goalOfAnotherUser_returnsFalseAndKeepsIt() {
        SavingsGoal bensGoal = saveGoal(ben, "Ben's car", "500000", LocalDate.of(2028, 1, 1));

        assertThat(goalRepository.deleteByIdAndUserId(bensGoal.getId(), ann)).isFalse();
        assertThat(goalRepository.findByIdAndUserId(bensGoal.getId(), ben)).isPresent();
    }

    @Test
    void findRecentByUserId_newestFirstWithGoalNameOnlyForThatUser() {
        SavingsGoal fund = saveGoal(ann, "Emergency Fund", "100000", LocalDate.of(2027, 1, 31));
        SavingsGoal holiday = saveGoal(ann, "Holiday", "80000", LocalDate.of(2027, 4, 30));
        SavingsGoal bensGoal = saveGoal(ben, "Ben's car", "500000", LocalDate.of(2028, 1, 1));
        contribute(fund, "1000", LocalDate.of(2026, 9, 1));
        contribute(holiday, "2000", LocalDate.of(2026, 11, 10));
        contribute(fund, "3000", LocalDate.of(2026, 10, 5));
        contribute(bensGoal, "9999", LocalDate.of(2026, 11, 30));

        List<SavingsContribution> recent = contributionRepository.findRecentByUserId(ann, 2);

        assertThat(recent).hasSize(2);
        assertThat(recent.get(0).getGoalName()).isEqualTo("Holiday");
        assertThat(recent.get(0).getAmount()).isEqualByComparingTo("2000");
        assertThat(recent.get(1).getGoalName()).isEqualTo("Emergency Fund");
        assertThat(recent.get(1).getContributionDate()).isEqualTo(LocalDate.of(2026, 10, 5));
    }
}
