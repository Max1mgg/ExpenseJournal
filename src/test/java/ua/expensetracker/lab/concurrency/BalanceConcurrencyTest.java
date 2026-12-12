package ua.expensetracker.lab.concurrency;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.service.WalletTransferService;
import java.math.BigDecimal;
import java.util.Currency;

/** Перевіряє демонстрації конкурентного оновлення та синхронізації балансів. */
class BalanceConcurrencyTest {
    /** Порівнює втрату оновлення без синхронізації з атомарним лічильником. */
    @Test
    void barrierMakesLostUpdateRepeatableAndAtomicCounterKeepsBoth() throws Exception {
        RaceConditionDemo demo = new RaceConditionDemo();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch release = new CountDownLatch(1);
            var first = pool.submit(() -> demo.incrementWithBarrier(ready, release));
            var second = pool.submit(() -> demo.incrementWithBarrier(ready, release));
            assertThat(ready.await(2, TimeUnit.SECONDS)).isTrue();
            release.countDown();
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
            assertThat(demo.value()).isEqualTo(1);

            AtomicBalance balance = new AtomicBalance();
            balance.add(5);
            balance.add(7);
            assertThat(balance.value()).isEqualTo(12);
        } finally {
            pool.shutdownNow();
        }
    }

    /** Перевіряє, що одночасні перекази у протилежних напрямках завершуються без взаємного блокування. */
    @Test
    void oppositeTransfersFinishWhenWalletLocksUseOneOrder() throws Exception {
        Currency uah = Currency.getInstance("UAH");
        Wallet left = new Wallet(1L, 1L, "left", uah, new Money(new BigDecimal("1000"), uah));
        Wallet right = new Wallet(2L, 1L, "right", uah, new Money(new BigDecimal("1000"), uah));
        WalletTransferService transfers = new WalletTransferService();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            var forward = pool.submit(() -> { for (int i = 0; i < 500; i++) transfers.transfer(left, right, new Money(BigDecimal.ONE, uah)); });
            var backward = pool.submit(() -> { for (int i = 0; i < 500; i++) transfers.transfer(right, left, new Money(BigDecimal.ONE, uah)); });
            forward.get(3, TimeUnit.SECONDS);
            backward.get(3, TimeUnit.SECONDS);
            assertThat(left.balance().amount()).isEqualByComparingTo("1000.00");
            assertThat(right.balance().amount()).isEqualByComparingTo("1000.00");
        } finally {
            pool.shutdownNow();
        }
    }
}
