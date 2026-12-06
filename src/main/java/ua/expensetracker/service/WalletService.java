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

/** All balance changes go through here; one lock per wallet makes them atomic. */
public final class WalletService {
    private static final BigDecimal MAX_DEPOSIT = new BigDecimal("1000000000");
    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999.99");
    private final Repository<Wallet> wallets;
    private final ConcurrentMap<Long, Object> locks = new ConcurrentHashMap<>();

    public WalletService(Repository<Wallet> wallets) { this.wallets = Objects.requireNonNull(wallets); }

    public Optional<Wallet> findPrimary(long userId) {
        return wallets.findByUserId(userId).stream().min(Comparator.comparing(Wallet::id));
    }

    public Wallet primaryWallet(long userId) {
        return findPrimary(userId).orElseThrow(() -> new ValidationException("Гаманець не знайдено"));
    }

    public Wallet require(long walletId) {
        return wallets.findById(walletId).orElseThrow(() -> new ValidationException("Гаманець не знайдено"));
    }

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

    public void withdraw(long walletId, Money amount) {
        synchronized (lock(walletId)) {
            Wallet wallet = require(walletId);
            if (wallet.balance().amount().compareTo(amount.amount()) < 0)
                throw new ValidationException("Недостатньо коштів на гаманці. Поповніть баланс");
            wallet.withdraw(amount);
            wallets.save(wallet);
        }
    }

    /** Silently ignores a missing wallet (it may have been deleted). */
    public void refund(long walletId, Money amount) {
        synchronized (lock(walletId)) {
            wallets.findById(walletId).ifPresent(wallet -> { wallet.deposit(amount); wallets.save(wallet); });
        }
    }

    public void adjust(long walletId, Money before, Money after) {
        int cmp = after.amount().compareTo(before.amount());
        if (cmp > 0) withdraw(walletId, after.subtract(before));
        else if (cmp < 0) refund(walletId, before.subtract(after));
    }

    private Object lock(long walletId) { return locks.computeIfAbsent(walletId, id -> new Object()); }
}
