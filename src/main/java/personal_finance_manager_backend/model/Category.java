package personal_finance_manager_backend.model;

/**
 * A spending or income category, e.g. "Transport" (EXPENSE) or "Salary" (INCOME).
 * Built-in categories have no owner (userId is null) and everyone can use them.
 * A category with a userId belongs to that user only.
 */
public class Category {

    private Long id;
    private Long userId;
    private String name;
    private TransactionType type;

    // Default constructor (used by the repository row mapper)
    public Category() {
    }

    public Category(Long id, Long userId, String name, TransactionType type) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.type = type;
    }

    public boolean isBuiltIn() {
        return userId == null;
    }

    public boolean isExpense() {
        return type == TransactionType.EXPENSE;
    }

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TransactionType getType() {
        return type;
    }

    public void setType(TransactionType type) {
        this.type = type;
    }
}
