package ua.expensetracker.exception;

/** A safe, user-facing validation error. */
public final class ValidationException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;
    public ValidationException(String message) { super(message); }
}
