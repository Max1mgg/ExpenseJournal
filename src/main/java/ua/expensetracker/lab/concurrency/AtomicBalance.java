package ua.expensetracker.lab.concurrency;

import java.util.concurrent.atomic.AtomicInteger;

/** Зберігає баланс і змінює його атомарними операціями. */
public final class AtomicBalance {
    private final AtomicInteger balance = new AtomicInteger();
    /** Атомарно додає суму до балансу та повертає нове значення. */
    public int add(int amount) { return balance.addAndGet(amount); }
    /** Повертає поточне значення балансу. */
    public int value() { return balance.get(); }
}
