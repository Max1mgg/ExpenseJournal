package ua.expensetracker.config;

import java.util.Map;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.H2CategoryRepository;
import ua.expensetracker.repository.H2ExpenseRepository;
import ua.expensetracker.repository.H2UserRepository;
import ua.expensetracker.repository.H2WalletRepository;
import ua.expensetracker.repository.Repository;
import ua.expensetracker.repository.memory.InMemoryRepository;
import ua.expensetracker.service.ExpenseAnalytics;
import ua.expensetracker.service.ExpenseService;
import ua.expensetracker.service.RegistrationService;
import ua.expensetracker.service.UserService;
import ua.expensetracker.util.PasswordHasher;
import ua.expensetracker.web.*;

/** Створює залежності застосунку та зіставляє URL-маршрути з контролерами. */
public final class ApplicationContext {
    private final Map<String, WebController> routes;
    private final Map<String, WebController> postRoutes;

    /** Збирає сервіси та маршрути для переданих репозиторіїв. */
    private ApplicationContext(Repository<User> users, Repository<Wallet> wallets,
                               Repository<Category> categories, Repository<Expense> expenses) {
        UserService userService = new UserService(users, new PasswordHasher());
        ExpenseService expenseService = new ExpenseService(expenses, wallets, categories);
        LoginController login = new LoginController(userService);
        RegistrationController registration = new RegistrationController(new RegistrationService(userService, wallets, categories));
        ExpenseController expense = new ExpenseController(expenseService);
        ReportController report = new ReportController(expenseService, new ExpenseAnalytics());
        ExpenseExportController export = new ExpenseExportController(expenseService);
        routes = Map.of("/login", login, "/register", registration, "/dashboard", expense,
                "/reports", report, "/export", export, "/logout", new LogoutController(),
                "/static/*", new StaticResourceController());
        postRoutes = Map.of("/login", login, "/register", registration, "/dashboard", expense,
                "/logout", new LogoutController());
    }

    /** Створює контекст застосунку зі сховищами в оперативній пам’яті. */
    public static ApplicationContext inMemory() {
        return new ApplicationContext(new InMemoryRepository<>(), new InMemoryRepository<>(),
                new InMemoryRepository<>(), new InMemoryRepository<>());
    }

    /** Створює контекст застосунку з постійними H2-репозиторіями. */
    public static ApplicationContext h2() {
        return new ApplicationContext(new H2UserRepository(), new H2WalletRepository(),
                new H2CategoryRepository(), new H2ExpenseRepository());
    }

    /** Створює контекст із переданими репозиторіями для застосунку або тестів. */
    public static ApplicationContext withRepositories(Repository<User> users, Repository<Wallet> wallets,
            Repository<Category> categories, Repository<Expense> expenses) {
        return new ApplicationContext(users, wallets, categories, expenses);
    }

    /** Повертає маршрути HTTP-запитів, що читають дані. */
    public Map<String, WebController> routes() { return routes; }
    /** Повертає маршрути HTTP-запитів, що змінюють дані. */
    public Map<String, WebController> postRoutes() { return postRoutes; }
}
