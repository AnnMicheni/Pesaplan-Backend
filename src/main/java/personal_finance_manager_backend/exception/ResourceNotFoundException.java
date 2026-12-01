package personal_finance_manager_backend.exception;

/**
 * Thrown when a record does not exist OR belongs to another user.
 * Both cases return 404, so nobody can find out which ids other users have.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
