package ua.expensetracker.service;

import java.util.Objects;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;

/** Locks both wallet objects in ascending id order so opposite transfers cannot deadlock. */
public final class WalletTransferService {
    public void transfer(Wallet from, Wallet to, Money amount) {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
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
