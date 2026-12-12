package ua.expensetracker.lab.concurrency;

/** Демонструє видимість прапорця volatile між потоками без гарантії атомарності складених операцій. */
public final class VolatileFlagDemo {
    private volatile boolean ready;
    /** Встановлює прапорець готовності, видимий іншим потокам. */
    public void signalReady() { ready = true; }
    /** Повертає поточне значення видимого між потоками прапорця. */
    public boolean isReady() { return ready; }
}
