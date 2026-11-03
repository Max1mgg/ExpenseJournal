package ua.expensetracker.lab.concurrency;

import java.util.concurrent.CountDownLatch;

/** Deliberately unsafe counter used only to demonstrate a lost update. */
public final class RaceConditionDemo {
    private int balance;

    public void incrementWithBarrier(CountDownLatch ready, CountDownLatch release) {
        int observed = balance;
        ready.countDown();
        try {
            release.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while demonstrating race condition", exception);
        }
        balance = observed + 1;
    }

    public int value() { return balance; }
}
