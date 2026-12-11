package personal_finance_manager_backend.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import personal_finance_manager_backend.dto.ChangePasswordRequest;
import personal_finance_manager_backend.dto.PreferencesRequest;
import personal_finance_manager_backend.dto.ProfileRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.UserProfile;
import personal_finance_manager_backend.repository.UserProfileRepository;

@Service
public class ProfileServiceImpl implements ProfileService {

    private static final String NOT_FOUND = "Account not found.";

    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileServiceImpl(UserProfileRepository profileRepository, PasswordEncoder passwordEncoder) {
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserProfile getProfile(Long userId) {
        return profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));
    }

    @Override
    public UserProfile updateProfile(Long userId, ProfileRequest request) {
        UserProfile profile = getProfile(userId);

        // The login token is tied to the email, so changing it would log the user out
        if (!profile.getEmail().equalsIgnoreCase(request.email().trim())) {
            throw new BusinessRuleException("email", "Your email address can't be changed.");
        }

        profile.changeDetails(
                request.firstName(),
                request.lastName(),
                request.phone(),
                request.country(),
                request.currency()
        );
        profileRepository.update(profile);
        return profile;
    }

    @Override
    public UserProfile updatePreferences(Long userId, PreferencesRequest request) {
        UserProfile profile = getProfile(userId);

        profile.changePreferences(
                request.language(),
                request.currency(),
                request.weekStart(),
                request.compactNumbers(),
                request.budgetAlerts(),
                request.goalReminders()
        );
        profileRepository.update(profile);
        return profile;
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest request) {
        String currentHash = profileRepository.findPasswordHash(userId)
                .orElseThrow(() -> new ResourceNotFoundException(NOT_FOUND));

        // 400 on the field, not 401: a 401 would make the frontend log the user out
        if (!passwordEncoder.matches(request.currentPassword(), currentHash)) {
            throw new BusinessRuleException("currentPassword", "Your current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), currentHash)) {
            throw new BusinessRuleException("newPassword", "Choose a password different from your current one.");
        }

        profileRepository.updatePasswordHash(userId, passwordEncoder.encode(request.newPassword()));
    }

    @Override
    @Transactional
    public void deleteAccount(Long userId) {
        // One transaction: either everything is deleted or nothing is
        if (!profileRepository.deleteWithData(userId)) {
            throw new ResourceNotFoundException(NOT_FOUND);
        }
    }
}
