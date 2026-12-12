package ua.expensetracker.lab.concurrency;

import java.util.concurrent.CountDownLatch;

/** Демонструє втрату оновлення лічильника в навмисно не синхронізованому коді. */
public final class RaceConditionDemo {
    private int balance;

    /** Зчитує баланс до бар’єра, а після нього записує оновлення на основі застарілого значення. */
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

    /** Повертає поточне значення демонстраційного балансу. */
    public int value() { return balance; }
}
