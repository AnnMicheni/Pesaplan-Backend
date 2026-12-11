package personal_finance_manager_backend.model;

import java.time.LocalDateTime;

/**
 * The parts of a user the Profile and Settings pages work with.
 * Kept separate from User (login and password) so each class has one job.
 *
 * The database stores one full_name. The frontend shows first and last name,
 * so this class splits it: the first word is the first name, the rest is the last name.
 */
public class UserProfile {

    private final Long id;
    private final String email;
    private final LocalDateTime memberSince;

    private String fullName;
    private String phone;
    private String country;
    private String currency;
    private String language;
    private String weekStart;
    private boolean compactNumbers;
    private boolean budgetAlerts;
    private boolean goalReminders;

    public UserProfile(Long id, String fullName, String email, String phone, String country,
                       String currency, String language, String weekStart, boolean compactNumbers,
                       boolean budgetAlerts, boolean goalReminders, LocalDateTime memberSince) {
        this.id = id;
        this.fullName = fullName == null ? "" : fullName.trim();
        this.email = email;
        this.phone = phone;
        this.country = country;
        this.currency = currency;
        this.language = language;
        this.weekStart = weekStart;
        this.compactNumbers = compactNumbers;
        this.budgetAlerts = budgetAlerts;
        this.goalReminders = goalReminders;
        this.memberSince = memberSince;
    }

    public String getFirstName() {
        return nameParts()[0];
    }

    public String getLastName() {
        String[] parts = nameParts();
        return parts.length > 1 ? parts[1] : "";
    }

    private String[] nameParts() {
        return fullName.split("\\s+", 2);
    }

    /** Personal details from the Profile page. Blank phone or country clears them. */
    public void changeDetails(String firstName, String lastName, String phone, String country, String currency) {
        this.fullName = (firstName.trim() + " " + lastName.trim()).trim();
        this.phone = blankToNull(phone);
        this.country = blankToNull(country);
        if (hasText(currency)) {
            this.currency = currency;
        }
    }

    /**
     * Preferences from the Settings page. The General tab and the Notifications tab
     * each send only their own fields, so a null value means "keep what is there".
     */
    public void changePreferences(String language, String currency, String weekStart,
                                  Boolean compactNumbers, Boolean budgetAlerts, Boolean goalReminders) {
        if (hasText(language)) this.language = language;
        if (hasText(currency)) this.currency = currency;
        if (hasText(weekStart)) this.weekStart = weekStart;
        if (compactNumbers != null) this.compactNumbers = compactNumbers;
        if (budgetAlerts != null) this.budgetAlerts = budgetAlerts;
        if (goalReminders != null) this.goalReminders = goalReminders;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String blankToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getCountry() { return country; }
    public String getCurrency() { return currency; }
    public String getLanguage() { return language; }
    public String getWeekStart() { return weekStart; }
    public boolean isCompactNumbers() { return compactNumbers; }
    public boolean isBudgetAlerts() { return budgetAlerts; }
    public boolean isGoalReminders() { return goalReminders; }
    public LocalDateTime getMemberSince() { return memberSince; }
}
