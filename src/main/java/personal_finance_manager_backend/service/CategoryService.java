package personal_finance_manager_backend.service;

import java.util.List;
import java.util.Optional;

import personal_finance_manager_backend.model.Category;

/** Looking up the categories a user may use. Other modules use this to validate a categoryId. */
public interface CategoryService {

    /** type is "INCOME", "EXPENSE", or null/blank for both. */
    List<Category> getCategories(Long userId, String type);

    /** Empty when the category does not exist or belongs to another user. */
    Optional<Category> findCategory(Long userId, Long categoryId);
}
