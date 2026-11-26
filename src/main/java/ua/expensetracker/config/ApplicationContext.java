package ua.expensetracker.config;

import java.util.Map;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.repository.jdbc.JdbcCategoryRepository;
import ua.expensetracker.repository.jdbc.JdbcExpenseRepository;
import ua.expensetracker.repository.jdbc.JdbcUserRepository;
import ua.expensetracker.repository.jdbc.JdbcWalletRepository;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.RegistrationService;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.UserService;
import ua.expensetracker.util.PasswordHasher;
import ua.expensetracker.web.*;

/** Explicit object graph for the application; dependencies are wired without a DI framework. */
public final class ApplicationContext {
    private static final java.util.List<String> INITIALIZATION_ORDER = DependencyGraph.order(Map.of(
            "passwordHasher", java.util.Set.of(), "userRepository", java.util.Set.of(),
            "walletRepository", java.util.Set.of(), "categoryRepository", java.util.Set.of(),
            "expenseRepository", java.util.Set.of(),
            "userService", java.util.Set.of("passwordHasher", "userRepository"),
            "expenseService", java.util.Set.of("walletRepository", "expenseRepository", "categoryRepository"),
            "registrationService", java.util.Set.of("userService", "walletRepository", "categoryRepository"),
            "controllers", java.util.Set.of("userService", "expenseService", "registrationService")));
    private final Map<String, WebController> routes;
    private final Map<String, WebController> publicRoutes;

    private ApplicationContext(Repository<User> users, Repository<Wallet> wallets,
                               Repository<Category> categories, Repository<Expense> expenses) {
        if (INITIALIZATION_ORDER.isEmpty()) throw new IllegalStateException("Application graph is empty");
        UserService userService = new UserService(users, new PasswordHasher());
        ExpenseService expenseService = new ExpenseService(expenses, wallets, categories);
        LoginController login = new LoginController(userService);
        RegistrationController registration = new RegistrationController(new RegistrationService(userService, wallets, categories));
        ExpenseController expense = new ExpenseController(expenseService);
        routes = Map.of("/login", login, "/register", registration, "/dashboard", expense,
                "/reports", new ReportController(expenseService, new ExpenseAnalytics()), "/logout", new LogoutController());
        publicRoutes = Map.of("/login", login, "/register", registration, "/dashboard", expense);
    }

    public static ApplicationContext inMemory() {
        return new ApplicationContext(new InMemoryRepository<>(), new InMemoryRepository<>(),
                new InMemoryRepository<>(), new InMemoryRepository<>());
    }

    public static ApplicationContext postgres(DatabaseConfig database) {
        return new ApplicationContext(new JdbcUserRepository(database::openConnectionUnchecked),
                new JdbcWalletRepository(database::openConnectionUnchecked),
                new JdbcCategoryRepository(database::openConnectionUnchecked),
                new JdbcExpenseRepository(database::openConnectionUnchecked));
    }

    /** Returns the documented dependency-safe construction order for application components. */
    public static java.util.List<String> initializationOrder() { return INITIALIZATION_ORDER; }

    public Map<String, WebController> routes() { return routes; }
    public Map<String, WebController> publicRoutes() { return publicRoutes; }
}
