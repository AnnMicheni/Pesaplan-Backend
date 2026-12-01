package personal_finance_manager_backend.exception;

import java.util.Map;

/**
 * Thrown when a request is well formed but breaks a business rule,
 * for example adding money to a goal that is already complete.
 * Returned as 400 with { message, fields } so the frontend can show
 * the message under the right input.
 */
public class BusinessRuleException extends RuntimeException {

    private final Map<String, String> fields;

    public BusinessRuleException(String message) {
        super(message);
        this.fields = Map.of();
    }

    public BusinessRuleException(String field, String message) {
        super(message);
        this.fields = Map.of(field, message);
    }

    public Map<String, String> getFields() {
        return fields;
    }
}
