package personal_finance_manager_backend.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import personal_finance_manager_backend.dto.ChangePasswordRequest;
import personal_finance_manager_backend.dto.PreferencesRequest;
import personal_finance_manager_backend.dto.ProfileRequest;
import personal_finance_manager_backend.dto.ProfileResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.ProfileService;

/** HTTP endpoints for the Profile and Settings pages. "me" is always the logged-in user. */
@RestController
@RequestMapping("/api/users/me")
public class ProfileController {

    private final ProfileService profileService;
    private final CurrentUserProvider currentUser;

    public ProfileController(ProfileService profileService, CurrentUserProvider currentUser) {
        this.profileService = profileService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public ProfileResponse getProfile() {
        return ProfileResponse.from(profileService.getProfile(currentUser.getCurrentUserId()));
    }

    @PutMapping
    public ProfileResponse updateProfile(@Valid @RequestBody ProfileRequest request) {
        return ProfileResponse.from(profileService.updateProfile(currentUser.getCurrentUserId(), request));
    }

    @PutMapping("/preferences")
    public ProfileResponse updatePreferences(@Valid @RequestBody PreferencesRequest request) {
        return ProfileResponse.from(profileService.updatePreferences(currentUser.getCurrentUserId(), request));
    }

    @PutMapping("/password")
    public Map<String, Boolean> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(currentUser.getCurrentUserId(), request);
        return Map.of("ok", true);
    }

    @DeleteMapping
    public Map<String, Boolean> deleteAccount() {
        profileService.deleteAccount(currentUser.getCurrentUserId());
        return Map.of("ok", true);
    }
}
