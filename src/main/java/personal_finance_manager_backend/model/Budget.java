package personal_finance_manager_backend.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

/**
 * A monthly spending limit for one category.
 *
 * spent is the total of the user's EXPENSE transactions in that category
 * and month. It is filled in by the service, so the budget can work out
 * its own usage (encapsulation).
 */
public class Budget {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private Long id;
    private Long userId;
    private Long categoryId;
    private String categoryName;
    private BigDecimal limitAmount;
    private YearMonth period;
    private BigDecimal spent = BigDecimal.ZERO;

    // Default constructor (used by the repository row mapper)
    public Budget() {
    }

    // Constructor for creating a new budget
    public Budget(Long userId, Long categoryId, String categoryName,
                  BigDecimal limitAmount, YearMonth period) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.limitAmount = limitAmount;
        this.period = period;
    }

    // ---------- Behaviour ----------

    /** Money left this month. Negative when the user has overspent. */
    public BigDecimal getRemaining() {
        return limitAmount.subtract(spent);
    }

    /** Percentage of the limit used, rounded to 2 decimal places. Can go above 100. */
    public double getUsagePercent() {
        if (limitAmount == null || limitAmount.signum() <= 0) {
            return 0;
        }
        return spent.multiply(ONE_HUNDRED)
                .divide(limitAmount, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** True only when spending has gone past the limit (exactly at the limit is not exceeded). */
    public boolean isExceeded() {
        return spent.compareTo(limitAmount) > 0;
    }

    /** True when the user has used at least the given percentage of the limit. */
    public boolean hasReached(double percent) {
        return getUsagePercent() >= percent;
    }

    // ---------- Getters and setters ----------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    /** Display name, loaded from the categories table. */
    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(BigDecimal limitAmount) {
        this.limitAmount = limitAmount;
    }

    public YearMonth getPeriod() {
        return period;
    }

    public void setPeriod(YearMonth period) {
        this.period = period;
    }

    public BigDecimal getSpent() {
        return spent;
    }

    public void setSpent(BigDecimal spent) {
        this.spent = spent == null ? BigDecimal.ZERO : spent;
    }
}
