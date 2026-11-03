package ua.expensetracker.repository;

import java.util.List;
import java.util.Optional;
import ua.expensetracker.model.BaseEntity;

public interface Repository<T extends BaseEntity> {
    T save(T entity);
    Optional<T> findById(Long id);
    List<T> findAll();
    boolean deleteById(Long id);
}
