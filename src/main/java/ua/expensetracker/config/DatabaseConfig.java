package ua.expensetracker.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/** Надає пул підключень до бази даних і створює схему таблиць. */
public class DatabaseConfig {

    private static final String URL = System.getProperty("expense.db.url",
            System.getenv().getOrDefault("EXPENSE_DB_URL",
                    "jdbc:h2:file:./data/expense_journal;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE"));
    private static final String USER = "sa";
    private static final String PASSWORD = "";
    private static final int POOL_SIZE = 5;
    private static final ArrayBlockingQueue<Connection> POOL = new ArrayBlockingQueue<>(POOL_SIZE);
    private static int createdConnections;
    private static boolean initialized = false;

    /** Повертає проксі підключення з пулу або створює нове підключення. */
    public static synchronized Connection getConnection() throws SQLException {
        Connection physical = POOL.poll();
        if (physical == null && createdConnections < POOL_SIZE) {
            createdConnections++;
            try {
                physical = DriverManager.getConnection(URL, USER, PASSWORD);
                if (!initialized) { initSchema(physical); initialized = true; }
            } catch (SQLException failure) {
                createdConnections--;
                throw failure;
            }
        } else if (physical == null) {
            try { physical = POOL.take(); }
            catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new SQLException("Interrupted while waiting for a database connection", exception);
            }
        }
        return pooled(physical);
    }

    /** Обгортає фізичне підключення проксі, що повертає його до пулу при закритті. */
    private static Connection pooled(Connection physical) {
        AtomicBoolean returned = new AtomicBoolean();
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("close")) {
                        if (returned.compareAndSet(false, true)) POOL.offer(physical);
                        return null;
                    }
                    if (method.getName().equals("isClosed") && returned.get()) return true;
                    try { return method.invoke(physical, args); }
                    catch (InvocationTargetException exception) { throw exception.getCause(); }
                });
    }

    /** Створює необхідні таблиці програми, якщо вони ще не існують. */
    private static void initSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGINT PRIMARY KEY,
                        username VARCHAR(30) UNIQUE NOT NULL,
                        password_hash VARCHAR(255) NOT NULL,
                        base_currency VARCHAR(10) NOT NULL,
                        locale VARCHAR(20) NOT NULL
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS wallets (
                        id BIGINT PRIMARY KEY,
                        user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        name VARCHAR(50) NOT NULL,
                        currency VARCHAR(10) NOT NULL,
                        balance NUMERIC(14, 2) NOT NULL
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id BIGINT PRIMARY KEY,
                        user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        parent_id BIGINT NULL,
                        name VARCHAR(50) NOT NULL
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS expenses (
                        id BIGINT PRIMARY KEY,
                        user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        wallet_id BIGINT NOT NULL REFERENCES wallets(id) ON DELETE CASCADE,
                        category_id BIGINT NOT NULL REFERENCES categories(id),
                        subcategory_id BIGINT NULL,
                        amount NUMERIC(14, 2) NOT NULL,
                        currency VARCHAR(10) NOT NULL,
                        expense_date DATE NOT NULL,
                        description VARCHAR(255) NULL,
                        counterparty VARCHAR(100) NULL,
                        location VARCHAR(100) NULL,
                        status VARCHAR(20) NOT NULL
                    )
                    """);
        }
    }
}
