package personal_finance_manager_backend.dto;

import jakarta.validation.constraints.Pattern;

/**
 * Body for PUT /api/users/me/preferences (the Settings page).
 * Every field is optional: the General tab sends language, currency, weekStart
 * and compactNumbers; the Notifications tab sends budgetAlerts and goalReminders.
 */
public record PreferencesRequest(

        @Pattern(regexp = "en|sw", message = "Choose English or Kiswahili.")
        String language,

        @Pattern(regexp = "KES|UGX|TZS|USD|EUR|GBP", message = "Choose a currency from the list.")
        String currency,

        @Pattern(regexp = "MONDAY|SUNDAY", message = "Choose Monday or Sunday.")
        String weekStart,

        Boolean compactNumbers,

        Boolean budgetAlerts,

        Boolean goalReminders
) {
}
