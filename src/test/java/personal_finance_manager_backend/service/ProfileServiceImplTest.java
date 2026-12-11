package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import personal_finance_manager_backend.dto.ChangePasswordRequest;
import personal_finance_manager_backend.dto.PreferencesRequest;
import personal_finance_manager_backend.dto.ProfileRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.UserProfile;
import personal_finance_manager_backend.repository.UserProfileRepository;

/** Service rules tested with a mocked repository and a real BCrypt encoder. */
@ExtendWith(MockitoExtension.class)
class ProfileServiceImplTest {

    private static final Long USER_ID = 7L;

    @Mock
    private UserProfileRepository profileRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private ProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProfileServiceImpl(profileRepository, passwordEncoder);
    }

    private UserProfile existing() {
        return new UserProfile(USER_ID, "Grace Njoroge", "grace@test.com", null, null, "KES", "en", "MONDAY",
                false, true, true, LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    @Test
    void getProfile_missingUser_throwsNotFound() {
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProfile(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateProfile_savesNewDetails() {
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.of(existing()));

        UserProfile saved = service.updateProfile(USER_ID,
                new ProfileRequest("Grace", "Wanjiru", "GRACE@test.com", "+254 712 345 678", "Kenya", "USD"));

        ArgumentCaptor<UserProfile> captor = ArgumentCaptor.forClass(UserProfile.class);
        verify(profileRepository).update(captor.capture());
        assertThat(captor.getValue().getFullName()).isEqualTo("Grace Wanjiru");
        assertThat(saved.getLastName()).isEqualTo("Wanjiru");
        assertThat(saved.getCurrency()).isEqualTo("USD");
        assertThat(saved.getCountry()).isEqualTo("Kenya");
    }

    @Test
    void updateProfile_differentEmail_isRejectedOnTheEmailField() {
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.of(existing()));

        assertThatThrownBy(() -> service.updateProfile(USER_ID,
                new ProfileRequest("Grace", "Njoroge", "new@test.com", null, null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(e -> assertThat(((BusinessRuleException) e).getFields()).containsKey("email"));

        verify(profileRepository, never()).update(any());
    }

    @Test
    void updatePreferences_onlyChangesWhatWasSent() {
        when(profileRepository.findById(USER_ID)).thenReturn(Optional.of(existing()));

        UserProfile saved = service.updatePreferences(USER_ID,
                new PreferencesRequest(null, null, null, null, false, null));

        verify(profileRepository).update(saved);
        assertThat(saved.isBudgetAlerts()).isFalse();
        assertThat(saved.isGoalReminders()).isTrue();
        assertThat(saved.getCurrency()).isEqualTo("KES");
    }

    @Test
    void changePassword_wrongCurrentPassword_isRejected() {
        when(profileRepository.findPasswordHash(USER_ID)).thenReturn(Optional.of(passwordEncoder.encode("old-password")));

        assertThatThrownBy(() -> service.changePassword(USER_ID,
                new ChangePasswordRequest("not-it", "new-password")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Your current password is incorrect.");

        verify(profileRepository, never()).updatePasswordHash(any(), anyString());
    }

    @Test
    void changePassword_sameAsCurrent_isRejected() {
        when(profileRepository.findPasswordHash(USER_ID)).thenReturn(Optional.of(passwordEncoder.encode("old-password")));

        assertThatThrownBy(() -> service.changePassword(USER_ID,
                new ChangePasswordRequest("old-password", "old-password")))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(e -> assertThat(((BusinessRuleException) e).getFields()).containsKey("newPassword"));
    }

    @Test
    void changePassword_savesAHashNotThePlainPassword() {
        when(profileRepository.findPasswordHash(USER_ID)).thenReturn(Optional.of(passwordEncoder.encode("old-password")));

        service.changePassword(USER_ID, new ChangePasswordRequest("old-password", "new-password"));

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(profileRepository).updatePasswordHash(eq(USER_ID), hash.capture());
        assertThat(hash.getValue()).isNotEqualTo("new-password");
        assertThat(passwordEncoder.matches("new-password", hash.getValue())).isTrue();
    }

    @Test
    void deleteAccount_missingUser_throwsNotFound() {
        when(profileRepository.deleteWithData(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteAccount(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAccount_deletesUserAndData() {
        when(profileRepository.deleteWithData(USER_ID)).thenReturn(true);

        service.deleteAccount(USER_ID);

        verify(profileRepository).deleteWithData(USER_ID);
    }
}
