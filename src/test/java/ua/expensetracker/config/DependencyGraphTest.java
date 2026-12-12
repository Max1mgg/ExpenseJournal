package ua.expensetracker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Перевіряє порядок компонентів і помилки графа залежностей. */
class DependencyGraphTest {
    /** Перевіряє, що залежності з’являються перед компонентами, які їх використовують. */
    @Test
    void ordersDependenciesBeforeDependents() {
        assertEquals(java.util.List.of("repository", "service", "controller"), DependencyGraph.order(Map.of(
                "controller", Set.of("service"), "service", Set.of("repository"), "repository", Set.of())));
    }

    /** Перевіряє відхилення залежності, відсутньої в графі. */
    @Test
    void rejectsUnknownDependencies() {
        assertThrows(IllegalArgumentException.class, () -> DependencyGraph.order(Map.of("service", Set.of("missing"))));
    }

    /** Перевіряє виявлення циклу між компонентами. */
    @Test
    void reportsCycles() {
        assertThrows(IllegalArgumentException.class, () -> DependencyGraph.order(Map.of(
                "first", Set.of("second"), "second", Set.of("first"))));
    }
}
