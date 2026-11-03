package ua.expensetracker.lab.concurrency;

import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Isolated, daemon-thread demonstration; never call from normal application code. */
public final class DeadlockDemo {
    private DeadlockDemo() { }

    public static boolean demonstratesDeadlock() throws InterruptedException {
        Object firstLock = new Object();
        Object secondLock = new Object();
        CountDownLatch eachHasOneLock = new CountDownLatch(2);
        Thread first = new Thread(() -> lockInOppositeOrder(firstLock, secondLock, eachHasOneLock), "deadlock-first");
        Thread second = new Thread(() -> lockInOppositeOrder(secondLock, firstLock, eachHasOneLock), "deadlock-second");
        first.setDaemon(true);
        second.setDaemon(true);
        first.start();
        second.start();
        if (!eachHasOneLock.await(2, TimeUnit.SECONDS)) return false;
        for (int attempt = 0; attempt < 20; attempt++) {
            long[] deadlocked = ManagementFactory.getThreadMXBean().findDeadlockedThreads();
            if (deadlocked != null && deadlocked.length >= 2) return true;
            Thread.sleep(25);
        }
        return false;
    }

    private static void lockInOppositeOrder(Object first, Object second, CountDownLatch ready) {
        synchronized (first) {
            ready.countDown();
            try {
                ready.await();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            }
            synchronized (second) { /* intentionally blocked */ }
        }
    }
}
