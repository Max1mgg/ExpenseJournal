package ua.expensetracker.repository.jdbc;

public final class JdbcRepositoryException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public JdbcRepositoryException(String message, Throwable cause) { super(message, cause); }
}
