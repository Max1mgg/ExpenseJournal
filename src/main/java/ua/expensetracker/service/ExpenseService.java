package ua.expensetracker.service;

import java.util.Objects;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.math.BigDecimal;
import java.time.LocalDate;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.ExpenseStatus;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.Repository;

/** Coordinates the first in-memory expense creation use case. */
public final class ExpenseService {
    private final Repository<Expense> expenses;
    private final Repository<Wallet> wallets;
    private final Repository<Category> categories;
    private final AtomicLong nextId;

    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets) {
        this(expenses, wallets, null);
    }

    public ExpenseService(Repository<Expense> expenses, Repository<Wallet> wallets,
                          Repository<Category> categories) {
        this.expenses = Objects.requireNonNull(expenses);
        this.wallets = Objects.requireNonNull(wallets);
        this.categories = categories;
        nextId = new AtomicLong(expenses.findAll().stream().mapToLong(Expense::id).max().orElse(0) + 1);
    }

    public List<Expense> findForUser(long userId) {
        return expenses.findAll().stream().filter(expense -> expense.userId() == userId).toList();
    }

    public List<Category> categoriesForUser(long userId) {
        if (categories == null) throw new IllegalStateException("Category repository is not configured");
        return categories.findAll().stream().filter(category -> category.userId() == userId).toList();
    }

    public Expense addForUser(long userId, BigDecimal amount, LocalDate date,
                              long categoryId, String description) {
        if (categories == null) throw new IllegalStateException("Category repository is not configured");
        Category category = categories.findById(categoryId)
                .filter(item -> item.userId() == userId)
                .orElseThrow(() -> new IllegalArgumentException("Select one of your categories"));
        Wallet wallet = wallets.findById(userId).filter(item -> item.userId() == userId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found"));
        Expense expense = Expense.builder().id(nextId.getAndIncrement()).userId(userId).walletId(wallet.id())
                .money(new Money(amount, wallet.currency())).date(date).category(category)
                .description(description).build();
        return add(expense);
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
            if (withdraw) wallets.save(wallet);
            return expenses.save(expense);
        } catch (RuntimeException failure) {
            if (withdraw) {
                wallet.deposit(expense.money());
                try {
                    wallets.save(wallet);
                } catch (RuntimeException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
            }
            throw failure;
        }
    }

    public boolean remove(long expenseId) {
        Expense expense = expenses.findById(expenseId).orElse(null);
        if (expense == null) return false;
        if (expense.status() == ExpenseStatus.CONFIRMED) {
            Wallet wallet = wallets.findById(expense.walletId()).orElseThrow();
            wallet.deposit(expense.money());
            wallets.save(wallet);
            if (!expenses.deleteById(expenseId)) {
                wallet.withdraw(expense.money());
                wallets.save(wallet);
                return false;
            }
        } else if (!expenses.deleteById(expenseId)) {
            return false;
        }
        return true;
    }
}
