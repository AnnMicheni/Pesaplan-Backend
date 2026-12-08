package personal_finance_manager_backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.CategoryResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.CategoryService;

/** GET /api/categories?type=EXPENSE feeds the category dropdowns in the frontend. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final CurrentUserProvider currentUser;

    public CategoryController(CategoryService categoryService, CurrentUserProvider currentUser) {
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<CategoryResponse> getCategories(@RequestParam(required = false) String type) {
        return categoryService.getCategories(currentUser.getCurrentUserId(), type)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
