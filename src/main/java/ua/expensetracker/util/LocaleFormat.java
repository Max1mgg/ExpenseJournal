package ua.expensetracker.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/** Форматує дати та суми відповідно до заданої локалі. */
public final class LocaleFormat {
    private final Locale locale;
    private final DateTimeFormatter dateFormatter;

    /** Створює форматувач для локалі та готує локалізований формат дати. */
    public LocaleFormat(Locale locale) {
        this.locale = Objects.requireNonNull(locale, "locale");
        dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale);
    }

    /** Форматує дату відповідно до локалі. */
    public String formatDate(LocalDate date) {
        return dateFormatter.format(Objects.requireNonNull(date, "date"));
    }

    /** Форматує суму з валютою та кількістю десяткових знаків цієї валюти. */
    public String formatMoney(BigDecimal amount, Currency currency) {
        NumberFormat format = NumberFormat.getCurrencyInstance(locale);
        format.setCurrency(Objects.requireNonNull(currency, "currency"));
        format.setMinimumFractionDigits(currency.getDefaultFractionDigits());
        format.setMaximumFractionDigits(currency.getDefaultFractionDigits());
        return format.format(Objects.requireNonNull(amount, "amount"));
    }

    /** Форматує число із заданою кількістю десяткових знаків. */
    public String formatAmount(BigDecimal amount, int fractionDigits) {
        NumberFormat format = NumberFormat.getNumberInstance(locale);
        format.setMinimumFractionDigits(fractionDigits);
        format.setMaximumFractionDigits(fractionDigits);
        return format.format(Objects.requireNonNull(amount, "amount"));
    }
}
