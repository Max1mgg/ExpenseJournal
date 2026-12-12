package ua.expensetracker.service;

/** Сигналізує про перевищення допустимої кількості невдалих спроб входу. */
public final class TooManyLoginAttemptsException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    /** Створює виняток про надмірну кількість невдалих спроб автентифікації. */
    public TooManyLoginAttemptsException() { super("Too many failed login attempts"); }
}
