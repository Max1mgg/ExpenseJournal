package ua.expensetracker.repository.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import ua.expensetracker.model.BaseEntity;
import ua.expensetracker.repository.Repository;

/** Реалізує універсальне потокобезпечне сховище сутностей у пам’яті. */
public class InMemoryRepository<T extends BaseEntity> implements Repository<T> {
    private final java.util.concurrent.ConcurrentMap<Long, T> entities = new java.util.concurrent.ConcurrentHashMap<>();

    /** Зберігає сутність за її наявним ідентифікатором. */
    @Override public T save(T entity) {
        Objects.requireNonNull(entity, "entity");
        if (entity.id() == null) throw new IllegalArgumentException("Entity id is required");
        entities.put(entity.id(), entity);
        return entity;
    }

    /** Повертає сутність із заданим ідентифікатором, якщо вона існує. */
    @Override public Optional<T> findById(Long id) {
        return Optional.ofNullable(entities.get(id));
    }

    /** Повертає копію списку всіх збережених сутностей. */
    @Override public List<T> findAll() {
        return new ArrayList<>(entities.values());
    }

    /** Видаляє сутність за ідентифікатором і повертає результат видалення. */
    @Override public boolean deleteById(Long id) {
        return entities.remove(id) != null;
    }
}
