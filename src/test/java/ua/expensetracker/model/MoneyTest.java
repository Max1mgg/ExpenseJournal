package ua.expensetracker.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

/** Перевіряє округлення грошових сум та сумісність валют в арифметиці. */
class MoneyTest {
    /** Переконується, що грошова сума округлюється до двох десяткових знаків. */
    @Test
    void roundsToTwoDecimalPlaces() {
        assertThat(new Money(new BigDecimal("10.125"), Currency.getInstance("UAH")).amount())
                .isEqualByComparingTo("10.13");
    }

    /** Перевіряє, що арифметика відхиляє операції між різними валютами. */
    @Test
    void refusesArithmeticAcrossCurrencies() {
        Money hryvnia = new Money(new BigDecimal("10"), Currency.getInstance("UAH"));
        Money dollar = new Money(new BigDecimal("1"), Currency.getInstance("USD"));
        assertThatThrownBy(() -> hryvnia.add(dollar)).isInstanceOf(IllegalArgumentException.class);
    }
}
