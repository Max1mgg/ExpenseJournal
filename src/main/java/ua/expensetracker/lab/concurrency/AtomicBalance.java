package ua.expensetracker.lab.concurrency;

import java.util.concurrent.atomic.AtomicInteger;

public final class AtomicBalance {
    private final AtomicInteger balance = new AtomicInteger();
    public int add(int amount) { return balance.addAndGet(amount); }
    public int value() { return balance.get(); }
}
