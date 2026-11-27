package ua.expensetracker.model;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class User extends BaseEntity {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private final String username;
    private final String passwordHash;
    private final Currency baseCurrency;
    private final Locale locale;

    public User(Long id, String username, String passwordHash, Currency baseCurrency, Locale locale) {
        super(id);
        String cleanUsername = Objects.requireNonNull(username, "username").trim();
        if (!USERNAME_PATTERN.matcher(cleanUsername).matches()) {
            throw new IllegalArgumentException("Username must be 3-30 letters, digits, or underscores");
        }
        this.username = cleanUsername;
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.baseCurrency = Objects.requireNonNull(baseCurrency, "baseCurrency");
        this.locale = Objects.requireNonNull(locale, "locale");
    }

    public String username() { return username; }
    public String passwordHash() { return passwordHash; }
    public Currency baseCurrency() { return baseCurrency; }
    public Locale locale() { return locale; }
}
