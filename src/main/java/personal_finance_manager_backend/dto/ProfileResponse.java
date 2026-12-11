package personal_finance_manager_backend.dto;

import personal_finance_manager_backend.model.UserProfile;

/**
 * What GET /api/users/me sends back. Profile and Settings both read it.
 * fullName is included as well, for any page that still uses it.
 */
public record ProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String phone,
        String country,
        String currency,
        String language,
        String weekStart,
        boolean compactNumbers,
        boolean budgetAlerts,
        boolean goalReminders,
        String memberSince
) {

    public static ProfileResponse from(UserProfile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getFullName(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getCountry(),
                profile.getCurrency(),
                profile.getLanguage(),
                profile.getWeekStart(),
                profile.isCompactNumbers(),
                profile.isBudgetAlerts(),
                profile.isGoalReminders(),
                // "YYYY-MM-DD", which the frontend turns into "Member since Dec 2026"
                profile.getMemberSince() == null ? null : profile.getMemberSince().toLocalDate().toString()
        );
    }
}
