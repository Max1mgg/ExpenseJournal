package ua.expensetracker.structure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Перевіряє порядок використання, витіснення та валідацію власного LRU-кешу. */
class LRUCacheTest {

    /** Переконується, що при переповненні витісняється найдавніше використаний запис. */
    @Test
    @DisplayName("Evicts the least recently used entry at capacity")
    void evictsLeastRecentlyUsedEntry() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("food", 1);
        cache.put("transport", 2);
        cache.get("food");
        cache.put("bills", 3);

        assertThat(cache.get("food")).isEqualTo(1);
        assertThat(cache.get("transport")).isNull();
        assertThat(cache.get("bills")).isEqualTo(3);
        assertThat(cache.size()).isEqualTo(2);
    }

    /** Перевіряє оновлення наявного значення та зміну його пріоритету використання. */
    @Test
    @DisplayName("Updates an existing value and marks it recently used")
    void updatesExistingEntry() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10);
        cache.put("c", 3);

        assertThat(cache.get("a")).isEqualTo(10);
        assertThat(cache.get("b")).isNull();
    }

    /** Перевіряє явне видалення елемента й очищення кешу. */
    @Test
    @DisplayName("Supports explicit removal and clear")
    void supportsRemovalAndClear() {
        LRUCache<String, Integer> cache = new LRUCache<>(3);
        cache.put("a", 1);
        cache.put("b", 2);

        assertThat(cache.remove("a")).isEqualTo(1);
        cache.clear();
        assertThat(cache.size()).isZero();
        assertThat(cache.get("b")).isNull();
    }

    /** Перевіряє відхилення нульової місткості та null-ключа. */
    @Test
    @DisplayName("Rejects zero capacity and null keys")
    void validatesInputs() {
        assertThatThrownBy(() -> new LRUCache<>(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LRUCache<>(2).put(null, 1))
                .isInstanceOf(NullPointerException.class);
    }
}
