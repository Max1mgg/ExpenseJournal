package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Перевіряє форматування дат і сум відповідно до української локалі. */
class LocaleFormatTest {
    /** Перевіряє локалізоване відображення дати та суми у гривнях. */
    @Test
    void formatsDateAndMoneyForSelectedLocale() {
        LocaleFormat format = new LocaleFormat(Locale.forLanguageTag("uk-UA"));
        assertThat(format.formatDate(LocalDate.of(2026, 3, 7))).contains("7", "2026");
        assertThat(format.formatMoney(new BigDecimal("1234.50"), Currency.getInstance("UAH")))
                .contains("1 234,50");
    }
}
