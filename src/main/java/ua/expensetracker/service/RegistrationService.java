package ua.expensetracker.service;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.User;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

/** Coordinates account registration with its initial wallet and category. */
public final class RegistrationService {
    private final UserService users;
    private final Repository<Wallet> wallets;
    private final Repository<Category> categories;
    private final AtomicLong nextCategoryId;

    public RegistrationService(UserService users, Repository<Wallet> wallets, Repository<Category> categories) {
        this.users = Objects.requireNonNull(users);
        this.wallets = Objects.requireNonNull(wallets);
        this.categories = Objects.requireNonNull(categories);
        nextCategoryId = new AtomicLong(categories.findAll().stream().mapToLong(Category::id).max().orElse(0) + 1);
    }

    public synchronized User register(String username, String password, Currency currency,
                                      java.util.Locale locale) {
        User user = users.register(username, password, currency, locale);
        long categoryId = nextCategoryId.getAndIncrement();
        try {
            wallets.save(new Wallet(user.id(), user.id(), "Основний", currency,
                    new Money(new BigDecimal("1000.00"), currency)));
            categories.save(new Category(categoryId, user.id(), null, "Інше"));
            return user;
        } catch (RuntimeException failure) {
            rollback(() -> categories.deleteById(categoryId), failure);
            rollback(() -> wallets.deleteById(user.id()), failure);
            rollback(() -> users.remove(user.id()), failure);
            throw failure;
        }
    }

    private static void rollback(Runnable action, RuntimeException failure) {
        try {
            action.run();
        } catch (RuntimeException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
