
package personal_finance_manager_backend.service;

import personal_finance_manager_backend.dto.DashboardResponse;

public interface DashboardService {

    DashboardResponse getDashboard(Long userId);
}
