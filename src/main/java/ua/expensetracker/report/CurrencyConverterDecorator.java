package ua.expensetracker.report;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;

/** Перетворює валюти сум у звіті за заданим курсом валютної пари. */
public final class CurrencyConverterDecorator extends ReportDecorator {
    private final List<Expense> converted;

    /** Перетворює витрати вкладеного звіту в цільову валюту за заданим курсом. */
    public CurrencyConverterDecorator(Report report, Currency from, Currency to, Map<String, BigDecimal> rates) {
        super(report);
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        BigDecimal rate = rates.get(from.getCurrencyCode() + ":" + to.getCurrencyCode());
        if (rate == null || rate.signum() <= 0) throw new IllegalArgumentException("Немає курсу для пари " + from + "→" + to);
        converted = report.expenses().stream().map(expense -> {
            if (!expense.money().currency().equals(from)) throw new IllegalArgumentException("Expense currency does not match conversion source");
            return Expense.builder().id(expense.id()).userId(expense.userId()).walletId(expense.walletId())
                    .money(new Money(expense.money().amount().multiply(rate), to)).date(expense.date())
                    .category(expense.category()).subcategoryId(expense.subcategoryId())
                    .description(expense.description()).counterparty(expense.counterparty()).location(expense.location())
                    .tags(expense.tags()).status(expense.status()).build();
        }).collect(Collectors.toUnmodifiableList());
    }

    /** Повертає витрати з перерахованими сумами. */
    @Override public List<Expense> expenses() { return converted; }
    /** Рендерить обгорнутий звіт, зберігаючи його форматування. */
    @Override public String render() { return report.render(); }
}
