package ua.expensetracker.model;

/** Надає спільний ідентифікатор сутностям, що зберігаються у сховищах. */
public abstract class BaseEntity {
    private Long id;

    /** Створює сутність із перевіреним ідентифікатором. */
    protected BaseEntity(Long id) {
        setId(id);
    }

    /** Повертає ідентифікатор сутності. */
    public Long id() {
        return id;
    }

    /** Встановлює ідентифікатор або очищує його, якщо передано null. */
    public final void setId(Long id) {
        if (id != null && id < 1) {
            throw new IllegalArgumentException("Id must be positive");
        }
        this.id = id;
    }
}
