package personal_finance_manager_backend.service;

import personal_finance_manager_backend.dto.ChangePasswordRequest;
import personal_finance_manager_backend.dto.PreferencesRequest;
import personal_finance_manager_backend.dto.ProfileRequest;
import personal_finance_manager_backend.model.UserProfile;

/** Manage Profile and Settings (Epic 1). */
public interface ProfileService {

    UserProfile getProfile(Long userId);

    UserProfile updateProfile(Long userId, ProfileRequest request);

    UserProfile updatePreferences(Long userId, PreferencesRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    void deleteAccount(Long userId);
}
