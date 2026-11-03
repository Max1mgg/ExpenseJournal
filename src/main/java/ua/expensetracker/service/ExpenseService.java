package ua.expensetracker.service;

import java.util.Objects;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

/** Coordinates the first in-memory expense creation use case. */
public final class ExpenseService {
    private final Repository<Expense> expenses;
    private final Repository<Wallet> wallets;

    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets) {
        this.expenses = Objects.requireNonNull(expenses);
        this.wallets = Objects.requireNonNull(wallets);
    }

    public Expense add(Expense expense) {
        Objects.requireNonNull(expense, "expense");
        Wallet wallet = wallets.findById(expense.walletId())
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        if (wallet.userId() != expense.userId()) throw new IllegalArgumentException("Wallet belongs to another user");
        if (!wallet.currency().equals(expense.money().currency())) throw new IllegalArgumentException("Currency mismatch");
        boolean withdraw = expense.status() == ExpenseStatus.CONFIRMED;
        if (withdraw) wallet.withdraw(expense.money());
        try {
            return expenses.save(expense);
        } catch (RuntimeException failure) {
            if (withdraw) wallet.deposit(expense.money());
            throw failure;
        }
    }

    public boolean remove(long expenseId) {
        Expense expense = expenses.findById(expenseId).orElse(null);
        if (expense == null) return false;
        if (!expenses.deleteById(expenseId)) return false;
        if (expense.status() == ExpenseStatus.CONFIRMED) {
            wallets.findById(expense.walletId()).orElseThrow().deposit(expense.money());
        }
        return true;
    }
}
