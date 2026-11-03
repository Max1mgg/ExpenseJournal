package ua.expensetracker.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

public final class LocaleFormat {
    private final Locale locale;
    private final DateTimeFormatter dateFormatter;

    public LocaleFormat(Locale locale) {
        this.locale = Objects.requireNonNull(locale, "locale");
        dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale);
    }

    public String formatDate(LocalDate date) {
        return dateFormatter.format(Objects.requireNonNull(date, "date"));
    }

    public String formatMoney(BigDecimal amount, Currency currency) {
        NumberFormat format = NumberFormat.getCurrencyInstance(locale);
        format.setCurrency(Objects.requireNonNull(currency, "currency"));
        format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
        format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        return format.format(Objects.requireNonNull(amount, "amount"));
    }
}
