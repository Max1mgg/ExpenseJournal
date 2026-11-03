package ua.expensetracker.filter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import ua.expensetracker.model.Expense;

public final class AmountFilterStrategy implements ExpenseFilterStrategy {
    private final BigDecimal minimum;
    private final BigDecimal maximum;
    public AmountFilterStrategy(BigDecimal minimum, BigDecimal maximum) {
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) throw new IllegalArgumentException("Minimum exceeds maximum");
        this.minimum = minimum; this.maximum = maximum;
    }
    @Override public List<Expense> filter(List<Expense> expenses) {
        return Objects.requireNonNull(expenses).stream().filter(item -> (minimum == null || item.money().amount().compareTo(minimum) >= 0)
                && (maximum == null || item.money().amount().compareTo(maximum) <= 0)).collect(Collectors.toList());
    }
}
