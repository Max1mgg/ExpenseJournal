package ua.expensetracker.service;

import java.util.Objects;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;

/** Coordinates the first in-memory expense creation use case. */
public final class ExpenseService {
    private final InMemoryRepository<Expense> expenses;
    private final InMemoryRepository<Wallet> wallets;

    public ExpenseService(InMemoryRepository<Expense> expenses, InMemoryRepository<Wallet> wallets) {
        this.expenses = Objects.requireNonNull(expenses);
        this.wallets = Objects.requireNonNull(wallets);
    }

    public Expense add(Expense expense) {
        Objects.requireNonNull(expense, "expense");
        Wallet wallet = wallets.findById(expense.walletId())
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        if (wallet.userId() != expense.userId()) throw new IllegalArgumentException("Wallet belongs to another user");
        if (!wallet.currency().equals(expense.money().currency())) throw new IllegalArgumentException("Currency mismatch");
        if (expense.status() == ExpenseStatus.CONFIRMED) wallet.withdraw(expense.money());
        return expenses.save(expense);
    }
}
