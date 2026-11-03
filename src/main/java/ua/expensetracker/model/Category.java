package ua.expensetracker.model;

import java.util.Locale;
import java.util.Objects;

public final class Category extends BaseEntity {
    private final long userId;
    private final Long parentId;
    private String name;

    public Category(Long id, long userId, Long parentId, String name) {
        super(id);
        if (userId < 1 || Objects.equals(id, parentId)) {
            throw new IllegalArgumentException("Invalid category owner or parent");
        }
        this.userId = userId;
        this.parentId = parentId;
        setName(name);
    }

    public long userId() { return userId; }
    public Long parentId() { return parentId; }
    public String name() { return name; }

    public void setName(String name) {
        String clean = Objects.requireNonNull(name, "name").trim();
        if (clean.isEmpty() || clean.length() > 50) {
            throw new IllegalArgumentException("Category name must contain 1 to 50 characters");
        }
        this.name = clean;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Category category)) return false;
        return id() != null && id().equals(category.id());
    }

    @Override
    public int hashCode() {
        return id() == null ? System.identityHashCode(this) : id().hashCode();
    }

    @Override
    public String toString() {
        return name.toLowerCase(Locale.ROOT);
    }
}
