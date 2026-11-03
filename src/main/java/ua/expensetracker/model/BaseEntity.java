package ua.expensetracker.model;

/** Shared identity for objects stored in repositories. */
public abstract class BaseEntity {
    private Long id;

    protected BaseEntity(Long id) {
        setId(id);
    }

    public Long id() {
        return id;
    }

    public final void setId(Long id) {
        if (id != null && id < 1) {
            throw new IllegalArgumentException("Id must be positive");
        }
        this.id = id;
    }
}
