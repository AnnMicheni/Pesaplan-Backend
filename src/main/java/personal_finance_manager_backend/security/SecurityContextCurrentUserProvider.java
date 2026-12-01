package personal_finance_manager_backend.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import personal_finance_manager_backend.exception.UnauthenticatedException;
import personal_finance_manager_backend.model.User;
import personal_finance_manager_backend.repository.UserRepository;

/**
 * Reads the email that JwtAuthenticationFilter put into the security context
 * and turns it into the user's database id.
 */
@Component
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    private final UserRepository userRepository;

    public SecurityContextCurrentUserProvider(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            throw new UnauthenticatedException("Authentication required or token is invalid.");
        }

        Object principal = authentication.getPrincipal();

        // The filter stored the whole User object
        if (principal instanceof User user && user.getId() != null) {
            return user.getId();
        }

        // The filter stored a Spring UserDetails, or just the email
        String email = principal instanceof UserDetails details ? details.getUsername()
                : principal instanceof String text ? text
                : null;

        if (email == null) {
            throw new UnauthenticatedException("Authentication required or token is invalid.");
        }

        return userRepository.findByEmail(email)
                .map(User::getId)
                .orElseThrow(() -> new UnauthenticatedException("Your account no longer exists. Please log in again."));
    }
}
