package ua.expensetracker.repository.memory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import ua.expensetracker.model.BaseEntity;
import ua.expensetracker.repository.Repository;

/** Simple generic repository for the early project stages. */
public class InMemoryRepository<T extends BaseEntity> implements Repository<T> {
    private final Map<Long, T> entities = new HashMap<>();

    @Override public T save(T entity) {
        Objects.requireNonNull(entity, "entity");
        if (entity.id() == null) throw new IllegalArgumentException("Entity id is required");
        entities.put(entity.id(), entity);
        return entity;
    }

    @Override public Optional<T> findById(Long id) {
        return Optional.ofNullable(entities.get(id));
    }

    @Override public List<T> findAll() {
        return new ArrayList<>(entities.values());
    }

    @Override public boolean deleteById(Long id) {
        return entities.remove(id) != null;
    }
}
