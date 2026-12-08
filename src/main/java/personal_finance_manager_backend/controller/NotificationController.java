package personal_finance_manager_backend.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.model.BudgetAlert;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.BudgetMonitor;

/** Feeds the notification bell in the frontend's top bar. */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final BudgetMonitor budgetMonitor;
    private final CurrentUserProvider currentUser;

    public NotificationController(BudgetMonitor budgetMonitor, CurrentUserProvider currentUser) {
        this.budgetMonitor = budgetMonitor;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<BudgetAlert> getNotifications() {
        return budgetMonitor.getAlerts(currentUser.getCurrentUserId());
    }
}
