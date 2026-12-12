package ua.expensetracker.exception;

/** Представляє безпечну помилку перевірки, яку можна показати користувачу. */
public final class ValidationException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;
    /** Створює помилку перевірки з повідомленням для користувача. */
    public ValidationException(String message) { super(message); }
}
