package personal_finance_manager_backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;
import personal_finance_manager_backend.repository.CategoryRepository;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public List<Category> getCategories(Long userId, String type) {
        return categoryRepository.findAvailableToUser(userId, parseType(type));
    }

    @Override
    public Optional<Category> findCategory(Long userId, Long categoryId) {
        if (categoryId == null) {
            return Optional.empty();
        }
        return categoryRepository.findAvailableById(categoryId, userId);
    }

    private TransactionType parseType(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        try {
            return TransactionType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new BusinessRuleException("type", "Use INCOME or EXPENSE.");
        }
    }
}
