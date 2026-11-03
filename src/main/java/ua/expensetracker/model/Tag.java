package ua.expensetracker.model;

import java.util.Locale;
import java.util.Objects;

public final class Tag extends BaseEntity {
    private final long userId;
    private final String name;

    public Tag(Long id, long userId, String name) {
        super(id);
        String clean = Objects.requireNonNull(name, "name").trim().toLowerCase(Locale.ROOT);
        if (userId < 1 || clean.isEmpty() || clean.length() > 30 || clean.contains(" ")) {
            throw new IllegalArgumentException("Tag must be 1-30 characters without spaces");
        }
        this.userId = userId;
        this.name = clean;
    }

    public long userId() { return userId; }
    public String name() { return name; }
}
