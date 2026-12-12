package ua.expensetracker.service;

import java.util.Objects;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.exception.ValidationException;
import java.math.BigDecimal;

/** Переказує кошти між гаманцями, блокуючи їх у сталому порядку для уникнення взаємного блокування. */
public final class WalletTransferService {
    /** Перевіряє переказ і переносить суму між двома гаманцями одного власника. */
    public void transfer(Wallet from, Wallet to, Money amount) {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        Objects.requireNonNull(amount);
        if (amount.amount().signum() <= 0 || amount.amount().compareTo(new BigDecimal("1000000000")) > 0)
            throw new ValidationException("Сума переказу має бути більшою за нуль і не перевищувати 1 000 000 000");
        if (from.id() == null || to.id() == null || from.id().equals(to.id())) {
            throw new IllegalArgumentException("Transfer requires two different persisted wallets");
        }
        Wallet first = from.id() < to.id() ? from : to;
        Wallet second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                if (from.userId() != to.userId()) throw new IllegalArgumentException("Wallet owners must match");
                from.withdraw(amount);
                to.deposit(amount);
            }
        }
    }
}
