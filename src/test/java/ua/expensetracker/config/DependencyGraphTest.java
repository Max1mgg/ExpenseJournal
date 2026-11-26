package ua.expensetracker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DependencyGraphTest {
    @Test
    void ordersDependenciesBeforeDependents() {
        assertEquals(java.util.List.of("repository", "service", "controller"), DependencyGraph.order(Map.of(
                "controller", Set.of("service"), "service", Set.of("repository"), "repository", Set.of())));
    }

    @Test
    void rejectsUnknownDependencies() {
        assertThrows(IllegalArgumentException.class, () -> DependencyGraph.order(Map.of("service", Set.of("missing"))));
    }

    @Test
    void reportsCycles() {
        assertThrows(IllegalArgumentException.class, () -> DependencyGraph.order(Map.of(
                "first", Set.of("second"), "second", Set.of("first"))));
    }
}
