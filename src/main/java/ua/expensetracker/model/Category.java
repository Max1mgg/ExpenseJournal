package ua.expensetracker.model;

import java.util.Objects;

/** Представляє категорію витрат користувача та її батьківську категорію. */
public final class Category extends BaseEntity {
    private final long userId;
    private final Long parentId;
    private String name;

    /** Створює категорію після перевірки власника та ідентифікатора батьківської категорії. */
    public Category(Long id, long userId, Long parentId, String name) {
        super(id);
        if (userId < 1 || Objects.equals(id, parentId)) {
            throw new IllegalArgumentException("Invalid category owner or parent");
        }
        this.userId = userId;
        this.parentId = parentId;
        setName(name);
    }

    /** Повертає ідентифікатор власника категорії. */
    public long userId() { return userId; }
    /** Повертає ідентифікатор батьківської категорії або null. */
    public Long parentId() { return parentId; }
    /** Повертає назву категорії. */
    public String name() { return name; }

    /** Перевіряє та встановлює назву категорії. */
    public void setName(String name) {
        String clean = Objects.requireNonNull(name, "name").trim();
        if (clean.isEmpty() || clean.length() > 50) {
            throw new IllegalArgumentException("Category name must contain 1 to 50 characters");
        }
        this.name = clean;
    }

    /** Порівнює категорії за їхніми збереженими ідентифікаторами. */
    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Category category)) return false;
        return id() != null && id().equals(category.id());
    }

    /** Повертає хеш-код за ідентифікатором або ідентичністю об’єкта. */
    @Override
    public int hashCode() {
        return id() == null ? System.identityHashCode(this) : id().hashCode();
    }

    /** Повертає назву категорії як її текстове представлення. */
    @Override
    public String toString() {
        return name;
    }
}
