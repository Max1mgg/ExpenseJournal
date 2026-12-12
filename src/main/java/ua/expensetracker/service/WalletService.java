package ua.expensetracker.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import ua.expensetracker.exception.ValidationException;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

/** Керує змінами балансу та синхронізує операції окремо для кожного гаманця. */
public final class WalletService {
    private static final BigDecimal MAX_DEPOSIT = new BigDecimal("1000000000");
    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999.99");
    private final Repository<Wallet> wallets;
    private final ConcurrentMap<Long, Object> locks = new ConcurrentHashMap<>();

    /** Створює сервіс для роботи зі сховищем гаманців. */
    public WalletService(Repository<Wallet> wallets) { this.wallets = Objects.requireNonNull(wallets); }

    /** Знаходить гаманець користувача з найменшим ідентифікатором. */
    public Optional<Wallet> findPrimary(long userId) {
        return wallets.findByUserId(userId).stream().min(Comparator.comparing(Wallet::id));
    }

    /** Повертає основний гаманець користувача або повідомляє про його відсутність. */
    public Wallet primaryWallet(long userId) {
        return findPrimary(userId).orElseThrow(() -> new ValidationException("Гаманець не знайдено"));
    }

    /** Завантажує гаманець за ідентифікатором або повідомляє про його відсутність. */
    public Wallet require(long walletId) {
        return wallets.findById(walletId).orElseThrow(() -> new ValidationException("Гаманець не знайдено"));
    }

    /** Перевіряє суму та зараховує її на основний гаманець користувача. */
    public Wallet deposit(long userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new ValidationException("Сума поповнення має бути більшою за нуль");
        if (amount.compareTo(MAX_DEPOSIT) > 0) throw new ValidationException("Сума не може перевищувати 1 000 000 000");
        if (amount.stripTrailingZeros().scale() > 2) throw new ValidationException("Сума може мати не більше двох знаків після коми");
        Wallet primary = primaryWallet(userId);
        synchronized (lock(primary.id())) {
            Wallet wallet = require(primary.id());
            Money money = new Money(amount, wallet.currency());
            if (wallet.balance().amount().add(money.amount()).compareTo(MAX_BALANCE) > 0)
                throw new ValidationException("Баланс гаманця занадто великий");
            wallet.deposit(money);
            return wallets.save(wallet);
        }
    }

    /** Перевіряє суму та знімає її з основного гаманця користувача. */
    public void withdrawFromPrimary(long userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) throw new ValidationException("Сума зняття має бути більшою за нуль");
        if (amount.compareTo(MAX_DEPOSIT) > 0) throw new ValidationException("Сума не може перевищувати 1 000 000 000");
        if (amount.stripTrailingZeros().scale() > 2) throw new ValidationException("Сума може мати не більше двох знаків після коми");
        Wallet primary = primaryWallet(userId);
        withdraw(primary.id(), new Money(amount, primary.currency()));
    }

    /** Списує кошти з гаманця та зберігає змінений баланс. */
    public void withdraw(long walletId, Money amount) {
        synchronized (lock(walletId)) {
            Wallet wallet = require(walletId);
            if (wallet.balance().amount().compareTo(amount.amount()) < 0)
                throw new ValidationException("Недостатньо коштів на гаманці. Поповніть баланс");
            wallet.withdraw(amount);
            wallets.save(wallet);
        }
    }

    /** Повертає кошти на гаманець і нічого не робить, якщо його вже видалено. */
    public void refund(long walletId, Money amount) {
        synchronized (lock(walletId)) {
            wallets.findById(walletId).ifPresent(wallet -> { wallet.deposit(amount); wallets.save(wallet); });
        }
    }

    /** Коригує баланс відповідно до різниці між старою та новою сумами. */
    public void adjust(long walletId, Money before, Money after) {
        int cmp = after.amount().compareTo(before.amount());
        if (cmp > 0) withdraw(walletId, after.subtract(before));
        else if (cmp < 0) refund(walletId, before.subtract(after));
    }

    /** Повертає спільне блокування для операцій із вказаним гаманцем. */
    private Object lock(long walletId) { return locks.computeIfAbsent(walletId, id -> new Object()); }
}
