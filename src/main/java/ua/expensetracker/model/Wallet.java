package ua.expensetracker.model;

import java.util.Currency;
import java.util.Objects;

/** Представляє гаманець користувача з валютою та поточним балансом. */
public final class Wallet extends BaseEntity {
    private final long userId;
    private final String name;
    private final Currency currency;
    private Money balance;

    /** Створює гаманець після перевірки власника, назви та валюти балансу. */
    public Wallet(Long id, long userId, String name, Currency currency, Money balance) {
        super(id);
        String cleanName = Objects.requireNonNull(name, "name").trim();
        if (userId < 1 || cleanName.isEmpty() || cleanName.length() > 50) {
            throw new IllegalArgumentException("Invalid wallet owner or name");
        }
        this.userId = userId;
        this.name = cleanName;
        this.currency = Objects.requireNonNull(currency, "currency");
        this.balance = Objects.requireNonNull(balance, "balance");
        if (!currency.equals(balance.currency())) {
            throw new IllegalArgumentException("Wallet and balance currencies must match");
        }
    }

    /** Повертає ідентифікатор власника гаманця. */
    public long userId() { return userId; }
    /** Повертає назву гаманця. */
    public String name() { return name; }
    /** Повертає валюту гаманця. */
    public Currency currency() { return currency; }
    /** Повертає поточний баланс гаманця. */
    public Money balance() { return balance; }

    /** Збільшує баланс на суму в валюті цього гаманця. */
    public void deposit(Money amount) {
        requireCurrency(amount);
        balance = balance.add(amount);
    }

    /** Зменшує баланс, якщо на ньому достатньо коштів. */
    public void withdraw(Money amount) {
        requireCurrency(amount);
        if (balance.amount().compareTo(amount.amount()) < 0) {
            throw new IllegalArgumentException("Недостатньо коштів");
        }
        balance = balance.subtract(amount);
    }

    /** Переконується, що операція використовує валюту гаманця. */
    private void requireCurrency(Money amount) {
        Objects.requireNonNull(amount, "amount");
        if (!currency.equals(amount.currency())) {
            throw new IllegalArgumentException("Currencies must match");
        }
    }
}
