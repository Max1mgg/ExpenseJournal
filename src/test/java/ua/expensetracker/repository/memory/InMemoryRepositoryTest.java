package ua.expensetracker.repository.memory;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;

class InMemoryRepositoryTest {
    @Test
    void savesFindsAndDeletesEntitiesById() {
        InMemoryRepository<Category> repository = new InMemoryRepository<>();
        Category category = new Category(1L, 2L, null, "Їжа");
        repository.save(category);

        assertThat(repository.findById(1L)).contains(category);
        assertThat(repository.findAll()).containsExactly(category);
        assertThat(repository.deleteById(1L)).isTrue();
        assertThat(repository.findById(1L)).isEmpty();
    }
}
