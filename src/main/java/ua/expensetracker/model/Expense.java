package ua.expensetracker.model;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Містить суму, дату, категорію та додаткові дані запису про витрату. */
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

    /** Створює витрату з полів конструктора після перевірки бізнес-обмежень. */
    private Expense(Builder builder) {
        super(builder.id);
        if (builder.userId < 1 || builder.walletId < 1) throw new IllegalArgumentException("Owner and wallet are required");
        userId = builder.userId;
        walletId = builder.walletId;
        money = Objects.requireNonNull(builder.money, "money");
        if (money.amount().signum() <= 0) {
            throw new IllegalArgumentException("Expense amount must be positive");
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

    /** Обрізає текстове поле до межі довжини та перетворює порожній рядок на null. */
    private static String limited(String value, int max, String field) {
        if (value == null) return null;
        String clean = value.trim();
        if (clean.length() > max) throw new IllegalArgumentException(field + " is too long");
        return clean.isEmpty() ? null : clean;
    }

    /** Створює будівельник для налаштування нової витрати. */
    public static Builder builder() { return new Builder(); }
    /** Повертає ідентифікатор власника витрати. */
    public long userId() { return userId; }
    /** Повертає ідентифікатор гаманця витрати. */
    public long walletId() { return walletId; }
    /** Повертає грошову суму витрати. */
    public Money money() { return money; }
    /** Повертає дату витрати. */
    public LocalDate date() { return date; }
    /** Повертає основну категорію витрати. */
    public Category category() { return category; }
    /** Повертає ідентифікатор підкатегорії або null. */
    public Long subcategoryId() { return subcategoryId; }
    /** Повертає опис витрати або null. */
    public String description() { return description; }
    /** Повертає контрагента витрати або null. */
    public String counterparty() { return counterparty; }
    /** Повертає місце витрати або null. */
    public String location() { return location; }
    /** Повертає незмінний набір тегів витрати. */
    public Set<Tag> tags() { return tags; }
    /** Повертає поточний статус витрати. */
    public ExpenseStatus status() { return status; }

    /** Позначає витрату скасованою, якщо вона ще не була скасована. */
    public void cancel() {
        if (status == ExpenseStatus.CANCELLED) throw new IllegalStateException("Cancelled expense is final");
        status = ExpenseStatus.CANCELLED;
    }

    /** Накопичує перевірені поля для створення об’єкта витрати. */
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

        /** Встановлює ідентифікатор витрати. */
        public Builder id(Long value) { id = value; return this; }
        /** Встановлює ідентифікатор власника витрати. */
        public Builder userId(long value) { userId = value; return this; }
        /** Встановлює ідентифікатор гаманця витрати. */
        public Builder walletId(long value) { walletId = value; return this; }
        /** Встановлює суму та валюту витрати. */
        public Builder money(Money value) { money = value; return this; }
        /** Встановлює дату витрати. */
        public Builder date(LocalDate value) { date = value; return this; }
        /** Встановлює основну категорію витрати. */
        public Builder category(Category value) { category = value; return this; }
        /** Встановлює ідентифікатор підкатегорії та очищує об’єкт підкатегорії. */
        public Builder subcategoryId(Long value) { subcategoryId = value; subcategory = null; return this; }
        /** Встановлює об’єкт підкатегорії та синхронізує його ідентифікатор. */
        public Builder subcategory(Category value) { subcategory = Objects.requireNonNull(value); subcategoryId = value.id(); return this; }
        /** Встановлює текстовий опис витрати. */
        public Builder description(String value) { description = value; return this; }
        /** Встановлює контрагента витрати. */
        public Builder counterparty(String value) { counterparty = value; return this; }
        /** Встановлює місце витрати. */
        public Builder location(String value) { location = value; return this; }
        /** Замінює наявні теги витрати переданим набором. */
        public Builder tags(Set<Tag> values) { tags.clear(); tags.addAll(values); return this; }
        /** Додає тег до витрати. */
        public Builder addTag(Tag value) { tags.add(Objects.requireNonNull(value)); return this; }
        /** Встановлює статус витрати. */
        public Builder status(ExpenseStatus value) { status = value; return this; }
        /** Створює витрату з налаштованих полів. */
        public Expense build() { return new Expense(this); }
    }
}
