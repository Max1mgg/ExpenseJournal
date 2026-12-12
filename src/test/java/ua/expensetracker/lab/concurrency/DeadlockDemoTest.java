package ua.expensetracker.lab.concurrency;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Перевіряє, що ізольована демонстрація створює виявлюване взаємне блокування. */
class DeadlockDemoTest {
    /** Переконується, що в окремому сценарії JVM виявляє заблоковані потоки. */
    @Test
    void isolatedDemoCreatesDetectableDeadlock() throws InterruptedException {
        assertThat(DeadlockDemo.demonstratesDeadlock()).isTrue();
    }
}
