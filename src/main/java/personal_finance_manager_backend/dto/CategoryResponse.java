package personal_finance_manager_backend.dto;

import personal_finance_manager_backend.model.Category;

/** The JSON the frontend receives for a category: { id, name, type, builtIn }. */
public record CategoryResponse(Long id, String name, String type, boolean builtIn) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType().name(),
                category.isBuiltIn()
        );
    }
}
