package personal_finance_manager_backend.repository;

import java.util.List;
import java.util.Optional;

import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;

/** Categories a user may use: the built-in ones plus their own. */
public interface CategoryRepository {

    /** type may be null for both income and expense categories. Built-in ones come first. */
    List<Category> findAvailableToUser(Long userId, TransactionType type);

    /** Empty when the category does not exist or belongs to another user. */
    Optional<Category> findAvailableById(Long categoryId, Long userId);
}
