package personal_finance_manager_backend.security;

/**
 * Answers "who is making this request?".
 * Controllers depend on this interface, so tests can replace it with a mock
 * instead of building a real JWT.
 */
public interface CurrentUserProvider {

    /** Throws UnauthenticatedException if nobody is logged in. */
    Long getCurrentUserId();
}
