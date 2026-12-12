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

/** Створює обліковий запис разом із початковим гаманцем і типовими категоріями. */
public final class RegistrationService {
    private static final java.util.List<String> DEFAULT_CATEGORIES = java.util.List.of(
            "Продукти", "Транспорт", "Житло", "Здоров’я", "Розваги", "Інше");
    private final UserService users;
    private final Repository<Wallet> wallets;
    private final Repository<Category> categories;
    private final AtomicLong nextCategoryId;
    private final AtomicLong nextWalletId;

    /** Ініціалізує реєстрацію та обчислює наступні ідентифікатори для нових даних. */
    public RegistrationService(UserService users, Repository<Wallet> wallets, Repository<Category> categories) {
        this.users = Objects.requireNonNull(users);
        this.wallets = Objects.requireNonNull(wallets);
        this.categories = Objects.requireNonNull(categories);
        nextCategoryId = new AtomicLong(categories.findAll().stream().mapToLong(Category::id).max().orElse(0) + 1);
        nextWalletId = new AtomicLong(wallets.findAll().stream().mapToLong(Wallet::id).max().orElse(0) + 1);
    }

    /** Реєструє користувача й атомарно створює його початковий гаманець та категорії. */
    public synchronized User register(String username, String password, Currency currency,
                                      java.util.Locale locale) {
        User user = users.register(username, password, currency, locale);
        java.util.List<Long> categoryIds = DEFAULT_CATEGORIES.stream()
                .map(ignored -> nextCategoryId.getAndIncrement()).toList();
        long walletId = nextWalletId.getAndIncrement();
        try {
            wallets.save(new Wallet(walletId, user.id(), "Основний", currency,
                    new Money(BigDecimal.ZERO, currency)));
            for (int index = 0; index < DEFAULT_CATEGORIES.size(); index++) {
                categories.save(new Category(categoryIds.get(index), user.id(), null, DEFAULT_CATEGORIES.get(index)));
            }
            return user;
        } catch (RuntimeException failure) {
            categoryIds.forEach(id -> rollback(() -> categories.deleteById(id), failure));
            rollback(() -> wallets.deleteById(walletId), failure);
            rollback(() -> users.remove(user.id()), failure);
            throw failure;
        }
    }

    /** Виконує компенсувальну дію, зберігаючи помилку відкату як пригнічений виняток. */
    private static void rollback(Runnable action, RuntimeException failure) {
        try {
            action.run();
        } catch (RuntimeException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        }
    }
}
