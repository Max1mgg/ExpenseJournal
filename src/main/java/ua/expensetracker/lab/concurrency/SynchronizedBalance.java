package ua.expensetracker.lab.concurrency;

public final class SynchronizedBalance {
    private int balance;
    public synchronized int add(int amount) { balance += amount; return balance; }
    public synchronized int value() { return balance; }
}
