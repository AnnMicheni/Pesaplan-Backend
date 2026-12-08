
package personal_finance_manager_backend.service;

import personal_finance_manager_backend.dto.ReportResponse;

public interface ReportService {

    ReportResponse getReportSummary(Long userId, int months);

    String exportReportCsv(Long userId, int months);
}
