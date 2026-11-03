package ua.expensetracker.lab.concurrency;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DeadlockDemoTest {
    @Test
    void isolatedDemoCreatesDetectableDeadlock() throws InterruptedException {
        assertThat(DeadlockDemo.demonstratesDeadlock()).isTrue();
    }
}
