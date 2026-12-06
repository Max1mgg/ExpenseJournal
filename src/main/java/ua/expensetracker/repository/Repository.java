package ua.expensetracker.repository;

import java.util.List;
import java.util.Optional;
import ua.expensetracker.model.BaseEntity;

public interface Repository<T extends BaseEntity> {
    T save(T entity);
    Optional<T> findById(Long id);
    List<T> findAll();
    boolean deleteById(Long id);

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
