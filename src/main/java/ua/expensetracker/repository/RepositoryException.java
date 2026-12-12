package ua.expensetracker.repository;

/** Повідомляє про помилку виконання операції зі сховищем. */
public final class RepositoryException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    /** Створює помилку репозиторію з описом і першопричиною. */
    public RepositoryException(String message, Throwable cause) { super(message, cause); }
}
