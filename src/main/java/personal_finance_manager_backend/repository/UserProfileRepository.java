package personal_finance_manager_backend.repository;

import java.util.Optional;

import personal_finance_manager_backend.model.UserProfile;

/** Reads and writes the profile, preferences and password of one user. */
public interface UserProfileRepository {

    Optional<UserProfile> findById(Long userId);

    /** Saves the name, phone, country and every preference. */
    void update(UserProfile profile);

    Optional<String> findPasswordHash(Long userId);

    void updatePasswordHash(Long userId, String passwordHash);

    /** Deletes the user and everything they own. Returns false if the user did not exist. */
    boolean deleteWithData(Long userId);
}
