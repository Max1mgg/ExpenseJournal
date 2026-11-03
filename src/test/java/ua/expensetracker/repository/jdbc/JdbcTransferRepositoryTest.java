package ua.expensetracker.repository.jdbc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Currency;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Money;

class JdbcTransferRepositoryTest {
    @Test
    void commitsBothWalletUpdatesAsOneTransaction() {
        FakeDatabase database = new FakeDatabase(false);
        repository(database).transfer(1, 10, 20, new Money(new BigDecimal("25"), Currency.getInstance("UAH")), "test");
        assertThat(database.commits).hasValue(1);
        assertThat(database.rollbacks).hasValue(0);
    }

    @Test
    void rollsBackAllChangesWhenTransferInsertFails() {
        FakeDatabase database = new FakeDatabase(true);
        assertThatThrownBy(() -> repository(database).transfer(1, 10, 20,
                new Money(new BigDecimal("25"), Currency.getInstance("UAH")), "test"))
                .isInstanceOf(JdbcRepositoryException.class);
        assertThat(database.commits).hasValue(0);
        assertThat(database.rollbacks).hasValue(1);
    }

    private JdbcTransferRepository repository(FakeDatabase database) {
        return new JdbcTransferRepository(database::connection);
    }

    private static final class FakeDatabase {
        private final boolean failInsert;
        private final AtomicInteger commits = new AtomicInteger();
        private final AtomicInteger rollbacks = new AtomicInteger();
        private final AtomicBoolean autoCommit = new AtomicBoolean(true);

        private FakeDatabase(boolean failInsert) { this.failInsert = failInsert; }

        private Connection connection() {
            return proxy(Connection.class, (method, args) -> switch (method.getName()) {
                case "getAutoCommit" -> autoCommit.get();
                case "setAutoCommit" -> { autoCommit.set((boolean) args[0]); yield null; }
                case "commit" -> { commits.incrementAndGet(); yield null; }
                case "rollback" -> { rollbacks.incrementAndGet(); yield null; }
                case "prepareStatement" -> statement((String) args[0]);
                case "close", "isClosed" -> method.getName().equals("isClosed");
                default -> defaultValue(method);
            });
        }

        private PreparedStatement statement(String sql) {
            return proxy(PreparedStatement.class, (method, args) -> {
                if (method.getName().equals("executeQuery")) return wallets();
                if (method.getName().equals("executeUpdate")) {
                    if (failInsert && sql.startsWith("INSERT INTO transfers")) throw new SQLException("simulated failure");
                    return 1;
                }
                return defaultValue(method);
            });
        }

        private ResultSet wallets() {
            Object[][] rows = {{10L, "UAH", new BigDecimal("100")}, {20L, "UAH", new BigDecimal("50")}};
            AtomicInteger index = new AtomicInteger(-1);
            return proxy(ResultSet.class, (method, args) -> switch (method.getName()) {
                case "next" -> index.incrementAndGet() < rows.length;
                case "getLong" -> rows[index.get()][0];
                case "getString" -> rows[index.get()][1];
                case "getBigDecimal" -> rows[index.get()][2];
                case "close", "isClosed" -> method.getName().equals("isClosed");
                default -> defaultValue(method);
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Invocation invocation) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (instance, method, args) -> invocation.call(method, args));
    }

    private static Object defaultValue(java.lang.reflect.Method method) {
        Class<?> type = method.getReturnType();
        if (!type.isPrimitive() || type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == double.class) return 0d;
        return null;
    }

    @FunctionalInterface private interface Invocation {
        Object call(Method method, Object[] args) throws Throwable;
    }
}
