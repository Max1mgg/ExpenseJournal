package ua.expensetracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Currency;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import ua.expensetracker.exception.ValidationException;
import ua.expensetracker.model.Money;
import ua.expensetracker.model.Wallet;
import ua.expensetracker.repository.memory.InMemoryRepository;

/** Перевіряє конкурентні поповнення, списання та валідацію сум гаманця. */
class WalletServiceTest {
    /** Переконується, що сто паралельних поповнень точно оновлюють баланс. */
    @Test
    void hundredParallelDepositsGiveExactBalance() throws Exception {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(BigDecimal.ZERO, uah)));
        WalletService service = new WalletService(wallets);
        var pool = Executors.newFixedThreadPool(16);
        try {
            var futures = new ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 0; i < 100; i++) futures.add(pool.submit(() -> service.deposit(1L, BigDecimal.ONE)));
            for (var future : futures) future.get(5, TimeUnit.SECONDS);
            assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("100.00");
        } finally {
            pool.shutdownNow();
        }
    }

    /** Перевіряє, що паралельні списання не створюють від’ємного балансу. */
    @Test
    void parallelWithdrawalsNeverMakeTheBalanceNegative() throws Exception {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(1L, 1L, "Main", uah, new Money(new BigDecimal("25"), uah)));
        WalletService service = new WalletService(wallets);
        var pool = Executors.newFixedThreadPool(16);
        try {
            var futures = new ArrayList<java.util.concurrent.Future<Boolean>>();
            for (int i = 0; i < 100; i++) futures.add(pool.submit(() -> {
                try {
                    service.withdraw(1L, new Money(BigDecimal.ONE, uah));
                    return true;
                } catch (ValidationException insufficientFunds) {
                    return false;
                }
            }));
            long successful = 0;
            for (var future : futures) if (future.get(5, TimeUnit.SECONDS)) successful++;
            assertThat(successful).isEqualTo(25);
            assertThat(wallets.findById(1L).orElseThrow().balance().amount()).isEqualByComparingTo("0.00");
            assertThat(wallets.findById(1L).orElseThrow().balance().amount().signum()).isNotNegative();
        } finally {
            pool.shutdownNow();
        }
    }

    /** Перевіряє валідацію поповнення та вибір гаманця з найменшим ідентифікатором. */
    @Test
    void depositValidatesAmountAndUsesTheLowestIdPrimaryWallet() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(20L, 1L, "Second", uah, new Money(BigDecimal.ZERO, uah)));
        wallets.save(new Wallet(10L, 1L, "Main", uah, new Money(BigDecimal.ZERO, uah)));
        WalletService service = new WalletService(wallets);

        assertThat(service.deposit(1L, BigDecimal.ONE).id()).isEqualTo(10L);
        assertThatThrownBy(() -> service.deposit(1L, BigDecimal.ZERO))
                .isInstanceOf(ValidationException.class).hasMessage("Сума поповнення має бути більшою за нуль");
        assertThatThrownBy(() -> service.deposit(1L, new BigDecimal("1.001")))
                .isInstanceOf(ValidationException.class).hasMessage("Сума може мати не більше двох знаків після коми");
    }

    /** Перевіряє списання з основного гаманця та відхилення суми понад баланс. */
    @Test
    void withdrawFromPrimaryWalletValidatesAmountAndRejectsInsufficientBalance() {
        Currency uah = Currency.getInstance("UAH");
        InMemoryRepository<Wallet> wallets = new InMemoryRepository<>();
        wallets.save(new Wallet(10L, 1L, "Main", uah, new Money(new BigDecimal("25.50"), uah)));
        WalletService service = new WalletService(wallets);

        service.withdrawFromPrimary(1L, new BigDecimal("10.25"));

        assertThat(wallets.findById(10L).orElseThrow().balance().amount()).isEqualByComparingTo("15.25");
        assertThatThrownBy(() -> service.withdrawFromPrimary(1L, new BigDecimal("20")))
                .isInstanceOf(ValidationException.class).hasMessage("Недостатньо коштів на гаманці. Поповніть баланс");
        assertThatThrownBy(() -> service.withdrawFromPrimary(1L, BigDecimal.ZERO))
                .isInstanceOf(ValidationException.class).hasMessage("Сума зняття має бути більшою за нуль");
        assertThatThrownBy(() -> service.withdrawFromPrimary(1L, new BigDecimal("1.001")))
                .isInstanceOf(ValidationException.class).hasMessage("Сума може мати не більше двох знаків після коми");
        assertThat(wallets.findById(10L).orElseThrow().balance().amount()).isEqualByComparingTo("15.25");
    }
}
