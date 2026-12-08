package personal_finance_manager_backend.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.BudgetLimitRequest;
import personal_finance_manager_backend.dto.BudgetRequest;
import personal_finance_manager_backend.dto.BudgetResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.BudgetService;

/** HTTP endpoints for budgets. No business rules live here. */
@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;
    private final CurrentUserProvider currentUser;

    public BudgetController(BudgetService budgetService, CurrentUserProvider currentUser) {
        this.budgetService = budgetService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<BudgetResponse> getBudgets(@RequestParam(required = false) String period) {
        return budgetService.getBudgets(currentUser.getCurrentUserId(), period)
                .stream()
                .map(BudgetResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse createBudget(@Valid @RequestBody BudgetRequest request) {
        return BudgetResponse.from(
                budgetService.createBudget(currentUser.getCurrentUserId(), request));
    }

    @PutMapping("/{id}")
    public BudgetResponse updateLimit(@PathVariable Long id,
                                      @Valid @RequestBody BudgetLimitRequest request) {
        return BudgetResponse.from(
                budgetService.updateLimit(currentUser.getCurrentUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> deleteBudget(@PathVariable Long id) {
        budgetService.deleteBudget(currentUser.getCurrentUserId(), id);
        return Map.of("ok", true);
    }
}
