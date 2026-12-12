package ua.expensetracker.repository.memory;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ua.expensetracker.model.Category;

/** Перевіряє конкурентність і основні операції репозиторію в пам’яті. */
class InMemoryRepositoryTest {
    /** Перевіряє паралельне збереження та видалення сутностей різними потоками. */
    @Test
    void supportsFiftyConcurrentSaversAndDeleters() throws Exception {
        var repository = new InMemoryRepository<Category>();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(50);
        var ready = new java.util.concurrent.CountDownLatch(50);
        var start = new java.util.concurrent.CountDownLatch(1);
        var saved = new java.util.concurrent.CountDownLatch(50);
        for (long id = 1; id <= 50; id++) {
            final long key = id;
            pool.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    repository.save(new Category(key, 1L, null, "C" + key));
                    saved.countDown();
                    saved.await();
                    repository.deleteById(key);
                } catch (InterruptedException exception) { Thread.currentThread().interrupt(); }
            });
        }
        ready.await(); start.countDown(); pool.shutdown();
        assertThat(pool.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        assertThat(repository.findAll()).isEmpty();
    }

    /** Перевіряє збереження, пошук і видалення сутності за її ідентифікатором. */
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
