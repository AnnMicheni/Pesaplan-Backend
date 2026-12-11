package personal_finance_manager_backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.model.BudgetAlert;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.BudgetMonitor;
import personal_finance_manager_backend.service.ProfileService;

/**
 * Feeds the notification bell in the frontend's top bar.
 * Respects the "Budget alerts" switch on the Settings page.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final BudgetMonitor budgetMonitor;
    private final ProfileService profileService;
    private final CurrentUserProvider currentUser;

    public NotificationController(BudgetMonitor budgetMonitor,
                                  ProfileService profileService,
                                  CurrentUserProvider currentUser) {
        this.budgetMonitor = budgetMonitor;
        this.profileService = profileService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<BudgetAlert> getNotifications() {
        Long userId = currentUser.getCurrentUserId();
        if (!profileService.getProfile(userId).isBudgetAlerts()) {
            return List.of();
        }
        return budgetMonitor.getAlerts(userId);
    }
}
