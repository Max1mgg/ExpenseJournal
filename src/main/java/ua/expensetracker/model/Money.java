package ua.expensetracker.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/** Зберігає суму грошей разом із валютою з точністю до двох знаків. */
public record Money(BigDecimal amount, Currency currency) {
    /** Перевіряє суму та валюту й округлює суму до сотих. */
    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Money cannot be negative");
        }
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    /** Додає суму іншого об’єкта за умови однакової валюти. */
    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    /** Віднімає суму іншого об’єкта, не допускаючи від’ємного результату. */
    public Money subtract(Money other) {
        requireSameCurrency(other);
        if (amount.compareTo(other.amount) < 0) {
            throw new IllegalArgumentException("Money cannot become negative");
        }
        return new Money(amount.subtract(other.amount), currency);
    }

    /** Перевіряє, що інша сума задана й має таку саму валюту. */
    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "other");
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currencies must match");
        }
    }
}
