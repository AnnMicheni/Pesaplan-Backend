package personal_finance_manager_backend.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.ContributionRequest;
import personal_finance_manager_backend.dto.ContributionResponse;
import personal_finance_manager_backend.dto.SavingsGoalResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.SavingsContributionService;

/**
 * HTTP endpoints for adding money to goals and listing recent deposits.
 */
@RestController
@RequestMapping("/api")
public class SavingsContributionController {

    private final SavingsContributionService contributionService;
    private final CurrentUserProvider currentUser;

    public SavingsContributionController(SavingsContributionService contributionService,
                                         CurrentUserProvider currentUser) {
        this.contributionService = contributionService;
        this.currentUser = currentUser;
    }

    @PostMapping("/goals/{goalId}/contributions")
    public SavingsGoalResponse addContribution(
            @PathVariable Long goalId,
            @Valid @RequestBody ContributionRequest request) {
        return SavingsGoalResponse.from(
                contributionService.addContribution(currentUser.getCurrentUserId(), goalId, request)
        );
    }

    @GetMapping("/contributions")
    public List<ContributionResponse> getRecentContributions(
            @RequestParam(defaultValue = "5") int limit) {

        return contributionService.getRecentContributions(currentUser.getCurrentUserId(), limit)
                .stream()
                .map(ContributionResponse::from)
                .toList();
    }
}
