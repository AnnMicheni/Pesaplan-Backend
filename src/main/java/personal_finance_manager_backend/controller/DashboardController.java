
package personal_finance_manager_backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.DashboardResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.DashboardService;

/**
 * Handles HTTP requests for the user's financial dashboard.
 * Business logic is delegated to DashboardService.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final CurrentUserProvider currentUser;

    public DashboardController(
            DashboardService dashboardService,
            CurrentUserProvider currentUser) {
        this.dashboardService = dashboardService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public DashboardResponse getDashboard() {
        Long userId = currentUser.getCurrentUserId();

        return dashboardService.getDashboard(userId);
    }
}
