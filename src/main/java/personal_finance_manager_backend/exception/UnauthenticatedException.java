package personal_finance_manager_backend.exception;

/** Thrown when there is no valid logged-in user for the request. */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException(String message) {
        super(message);
    }
}
