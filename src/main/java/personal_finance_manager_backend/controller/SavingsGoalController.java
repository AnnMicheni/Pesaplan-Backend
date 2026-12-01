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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.SavingsGoalRequest;
import personal_finance_manager_backend.dto.SavingsGoalResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.SavingsGoalService;

/** HTTP endpoints for savings goals. No business rules live here. */
@RestController
@RequestMapping("/api/goals")
public class SavingsGoalController {

    private final SavingsGoalService goalService;
    private final CurrentUserProvider currentUser;

    public SavingsGoalController(SavingsGoalService goalService,
                                 CurrentUserProvider currentUser) {
        this.goalService = goalService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<SavingsGoalResponse> getGoals() {
        return goalService.getGoals(currentUser.getCurrentUserId())
                .stream()
                .map(SavingsGoalResponse::from)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavingsGoalResponse createGoal(@Valid @RequestBody SavingsGoalRequest request) {
        return SavingsGoalResponse.from(
                goalService.createGoal(currentUser.getCurrentUserId(), request)
        );
    }

    @PutMapping("/{id}")
    public SavingsGoalResponse updateGoal(@PathVariable Long id,
                                          @Valid @RequestBody SavingsGoalRequest request) {
        return SavingsGoalResponse.from(
                goalService.updateGoal(currentUser.getCurrentUserId(), id, request)
        );
    }

    @DeleteMapping("/{id}")
    public Map<String, Boolean> deleteGoal(@PathVariable Long id) {
        goalService.deleteGoal(currentUser.getCurrentUserId(), id);
        return Map.of("ok", true);
    }
}
