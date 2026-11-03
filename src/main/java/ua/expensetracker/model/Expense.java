package ua.expensetracker.model;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public final class Expense extends BaseEntity {
    private final long userId;
    private final long walletId;
    private final Money money;
    private final LocalDate date;
    private final Category category;
    private final Long subcategoryId;
    private final String description;
    private final String counterparty;
    private final String location;
    private final Set<Tag> tags;
    private ExpenseStatus status;

    private Expense(Builder builder) {
        super(builder.id);
        if (builder.userId < 1 || builder.walletId < 1) throw new IllegalArgumentException("Owner and wallet are required");
        userId = builder.userId;
        walletId = builder.walletId;
        money = Objects.requireNonNull(builder.money, "money");
        if (money.amount().signum() <= 0 || money.amount().compareTo(new java.math.BigDecimal("1000000000")) > 0) {
            throw new IllegalArgumentException("Expense amount must be positive and at most 1,000,000,000");
        }
        date = Objects.requireNonNull(builder.date, "date");
        category = Objects.requireNonNull(builder.category, "category");
        if (category.userId() != userId) throw new IllegalArgumentException("Category must belong to the expense owner");
        if (builder.subcategory != null) {
            if (builder.subcategory.userId() != userId || !Objects.equals(builder.subcategory.parentId(), category.id())) {
                throw new IllegalArgumentException("Subcategory must belong to the selected category and owner");
            }
            subcategoryId = builder.subcategory.id();
        } else {
            subcategoryId = builder.subcategoryId;
        }
        description = limited(builder.description, 255, "description");
        counterparty = limited(builder.counterparty, 100, "counterparty");
        location = limited(builder.location, 100, "location");
        tags = Set.copyOf(builder.tags);
        if (tags.size() > 10 || tags.stream().anyMatch(tag -> tag.userId() != userId)) {
            throw new IllegalArgumentException("Expense has invalid tags");
        }
        status = Objects.requireNonNull(builder.status, "status");
        if (status == ExpenseStatus.CONFIRMED && date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Confirmed expense date cannot be in the future");
        }
    }

    private static String limited(String value, int max, String field) {
        if (value == null) return null;
        String clean = value.trim();
        if (clean.length() > max) throw new IllegalArgumentException(field + " is too long");
        return clean.isEmpty() ? null : clean;
    }

    public static Builder builder() { return new Builder(); }
    public long userId() { return userId; }
    public long walletId() { return walletId; }
    public Money money() { return money; }
    public LocalDate date() { return date; }
    public Category category() { return category; }
    public Long subcategoryId() { return subcategoryId; }
    public String description() { return description; }
    public String counterparty() { return counterparty; }
    public String location() { return location; }
    public Set<Tag> tags() { return tags; }
    public ExpenseStatus status() { return status; }

    public void cancel() {
        if (status == ExpenseStatus.CANCELLED) throw new IllegalStateException("Cancelled expense is final");
        status = ExpenseStatus.CANCELLED;
    }

    public static final class Builder {
        private Long id;
        private long userId;
        private long walletId;
        private Money money;
        private LocalDate date = LocalDate.now();
        private Category category;
        private Long subcategoryId;
        private Category subcategory;
        private String description;
        private String counterparty;
        private String location;
        private final Set<Tag> tags = new LinkedHashSet<>();
        private ExpenseStatus status = ExpenseStatus.CONFIRMED;

        public Builder id(Long value) { id = value; return this; }
        public Builder userId(long value) { userId = value; return this; }
        public Builder walletId(long value) { walletId = value; return this; }
        public Builder money(Money value) { money = value; return this; }
        public Builder date(LocalDate value) { date = value; return this; }
        public Builder category(Category value) { category = value; return this; }
        public Builder subcategoryId(Long value) { subcategoryId = value; subcategory = null; return this; }
        public Builder subcategory(Category value) { subcategory = Objects.requireNonNull(value); subcategoryId = value.id(); return this; }
        public Builder description(String value) { description = value; return this; }
        public Builder counterparty(String value) { counterparty = value; return this; }
        public Builder location(String value) { location = value; return this; }
        public Builder tags(Set<Tag> values) { tags.clear(); tags.addAll(values); return this; }
        public Builder addTag(Tag value) { tags.add(Objects.requireNonNull(value)); return this; }
        public Builder status(ExpenseStatus value) { status = value; return this; }
        public Expense build() { return new Expense(this); }
    }
}
