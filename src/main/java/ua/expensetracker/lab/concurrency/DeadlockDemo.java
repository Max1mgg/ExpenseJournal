package ua.expensetracker.lab.concurrency;

import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Демонструє взаємне блокування двох потоків у ізольованому сценарії. */
public final class DeadlockDemo {
    /** Забороняє створювати екземпляри класу зі статичним демонстраційним методом. */
    private DeadlockDemo() { }

    /** Запускає два демо-потоки й повідомляє, чи було виявлено взаємне блокування. */
    public static boolean demonstratesDeadlock() throws InterruptedException {
        LockPair locks = new LockPair();
        CountDownLatch eachHasOneLock = new CountDownLatch(2);
        Thread first = new Thread(() -> locks.firstThenSecond(eachHasOneLock), "deadlock-first");
        Thread second = new Thread(() -> locks.secondThenFirst(eachHasOneLock), "deadlock-second");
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

    /** Зберігає два блокування та методи захоплення їх у протилежному порядку. */
    private static final class LockPair {
        private final Object first = new Object();
        private final Object second = new Object();

        /** Захоплює перше блокування, а потім намагається захопити друге. */
        private void firstThenSecond(CountDownLatch ready) {
            synchronized (first) {
                waitUntilBothThreadsHoldOneLock(ready);
                synchronized (second) { /* intentionally blocked */ }
            }
        }

        /** Захоплює друге блокування, а потім намагається захопити перше. */
        private void secondThenFirst(CountDownLatch ready) {
            synchronized (second) {
                waitUntilBothThreadsHoldOneLock(ready);
                synchronized (first) { /* intentionally blocked */ }
            }
        }

        /** Чекає, доки обидва потоки захоплять по одному блокуванню. */
        private void waitUntilBothThreadsHoldOneLock(CountDownLatch ready) {
            ready.countDown();
            try {
                ready.await();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
