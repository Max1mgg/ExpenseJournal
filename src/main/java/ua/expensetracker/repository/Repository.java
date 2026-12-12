package ua.expensetracker.repository;

import java.util.List;
import java.util.Optional;
import ua.expensetracker.model.BaseEntity;

/** Визначає базові операції збереження та пошуку сутностей. */
public interface Repository<T extends BaseEntity> {
    /** Зберігає сутність і повертає її з актуальним станом. */
    T save(T entity);
    /** Знаходить сутність за ідентифікатором. */
    Optional<T> findById(Long id);
    /** Повертає всі сутності зі сховища. */
    List<T> findAll();
    /** Видаляє сутність за ідентифікатором і повідомляє, чи її було знайдено. */
    boolean deleteById(Long id);

    /** Повертає сутності, що належать указаному користувачу. */
    default List<T> findByUserId(long userId) {
        return findAll().stream().filter(entity -> {
            if (entity instanceof ua.expensetracker.model.Expense value) return value.userId() == userId;
            if (entity instanceof ua.expensetracker.model.Category value) return value.userId() == userId;
            if (entity instanceof ua.expensetracker.model.Wallet value) return value.userId() == userId;
            if (entity instanceof ua.expensetracker.model.User value) return value.id() == userId;
            return false;
        }).toList();
    }
}
