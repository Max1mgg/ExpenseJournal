package ua.expensetracker.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;
import ua.expensetracker.model.Expense;
import ua.expensetracker.model.Money;

class ReportDecoratorTest {
    private Expense expense() {
        return Expense.builder().id(1L).userId(1L).walletId(1L)
                .money(new Money(new BigDecimal("100"), Currency.getInstance("UAH")))
                .date(LocalDate.now()).category(new Category(1L, 1L, null, "Їжа, напої")).build();
    }

    @Test
    void decoratorsConvertCurrencyAndFormatHtmlOrCsv() {
        Report converted = new CurrencyConverterDecorator(new BasicReport(List.of(expense())),
                Currency.getInstance("UAH"), Currency.getInstance("USD"), Map.of("UAH:USD", new BigDecimal("0.025")));
        Report html = new HtmlFormatDecorator(converted);
        Report csv = new CsvFormatDecorator(converted);

        assertThat(html.render()).contains("<table>", "2.50", "USD");
        assertThat(csv.render()).contains("date,amount,currency,category", "2.50", "USD");
    }
}
