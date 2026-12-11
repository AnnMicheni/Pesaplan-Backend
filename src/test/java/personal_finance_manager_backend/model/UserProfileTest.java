package personal_finance_manager_backend.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class UserProfileTest {

    private UserProfile profile(String fullName) {
        return new UserProfile(1L, fullName, "grace@test.com", null, null, "KES", "en", "MONDAY",
                false, true, true, LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    @Test
    void splitsFullNameIntoFirstAndLast() {
        UserProfile profile = profile("Grace Njoroge");

        assertThat(profile.getFirstName()).isEqualTo("Grace");
        assertThat(profile.getLastName()).isEqualTo("Njoroge");
    }

    @Test
    void everythingAfterTheFirstWordIsTheLastName() {
        UserProfile profile = profile("  Ann   Wanjiru Micheni ");

        assertThat(profile.getFirstName()).isEqualTo("Ann");
        assertThat(profile.getLastName()).isEqualTo("Wanjiru Micheni");
    }

    @Test
    void oneWordNameHasEmptyLastName() {
        UserProfile profile = profile("Grace");

        assertThat(profile.getFirstName()).isEqualTo("Grace");
        assertThat(profile.getLastName()).isEmpty();
    }

    @Test
    void changeDetails_joinsNameAndClearsBlankOptionalFields() {
        UserProfile profile = profile("Old Name");

        profile.changeDetails(" Grace ", " Njoroge ", "  ", "", "USD");

        assertThat(profile.getFullName()).isEqualTo("Grace Njoroge");
        assertThat(profile.getPhone()).isNull();
        assertThat(profile.getCountry()).isNull();
        assertThat(profile.getCurrency()).isEqualTo("USD");
    }

    @Test
    void changeDetails_blankCurrencyKeepsTheOldOne() {
        UserProfile profile = profile("Grace Njoroge");

        profile.changeDetails("Grace", "Njoroge", "+254 712 345 678", "Kenya", "");

        assertThat(profile.getCurrency()).isEqualTo("KES");
        assertThat(profile.getPhone()).isEqualTo("+254 712 345 678");
        assertThat(profile.getCountry()).isEqualTo("Kenya");
    }

    @Test
    void changePreferences_nullMeansKeep() {
        UserProfile profile = profile("Grace Njoroge");

        // The Notifications tab only sends the two switches
        profile.changePreferences(null, null, null, null, false, null);

        assertThat(profile.isBudgetAlerts()).isFalse();
        assertThat(profile.isGoalReminders()).isTrue();
        assertThat(profile.getLanguage()).isEqualTo("en");
        assertThat(profile.getCurrency()).isEqualTo("KES");
        assertThat(profile.getWeekStart()).isEqualTo("MONDAY");
        assertThat(profile.isCompactNumbers()).isFalse();
    }

    @Test
    void changePreferences_generalTab() {
        UserProfile profile = profile("Grace Njoroge");

        profile.changePreferences("sw", "UGX", "SUNDAY", true, null, null);

        assertThat(profile.getLanguage()).isEqualTo("sw");
        assertThat(profile.getCurrency()).isEqualTo("UGX");
        assertThat(profile.getWeekStart()).isEqualTo("SUNDAY");
        assertThat(profile.isCompactNumbers()).isTrue();
        assertThat(profile.isBudgetAlerts()).isTrue();
    }
}
