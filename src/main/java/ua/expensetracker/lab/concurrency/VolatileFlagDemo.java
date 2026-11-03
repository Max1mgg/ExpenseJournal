package ua.expensetracker.lab.concurrency;

/** volatile makes a flag visible across threads; it does not make balance++ atomic. */
public final class VolatileFlagDemo {
    private volatile boolean ready;
    public void signalReady() { ready = true; }
    public boolean isReady() { return ready; }
}
