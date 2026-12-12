package ua.expensetracker.lab.concurrency;

/** Забезпечує синхронізоване оновлення та читання балансу. */
public final class SynchronizedBalance {
    private int balance;
    /** Додає суму до балансу під блокуванням об’єкта. */
    public synchronized int add(int amount) { balance += amount; return balance; }
    /** Повертає баланс під блокуванням об’єкта. */
    public synchronized int value() { return balance; }
}
