package ua.expensetracker.config;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Упорядковує компоненти за залежностями та виявляє циклічні залежності. */
public final class DependencyGraph {
    /** Забороняє створювати екземпляри класу зі статичним алгоритмом. */
    private DependencyGraph() { }

    /** Повертає топологічний порядок компонентів або повідомляє про невідомі чи циклічні залежності. */
    public static List<String> order(Map<String, Set<String>> dependencies) {
        Map<String, Integer> remaining = new HashMap<>();
        Map<String, Set<String>> dependents = new HashMap<>();
        dependencies.keySet().forEach(name -> {
            remaining.put(name, 0);
            dependents.put(name, new TreeSet<>());
        });
        dependencies.forEach((name, required) -> {
            for (String dependency : required) {
                if (!dependencies.containsKey(dependency)) {
                    throw new IllegalArgumentException("Unknown dependency: " + dependency + " required by " + name);
                }
                remaining.merge(name, 1, Integer::sum);
                dependents.get(dependency).add(name);
            }
        });
        ArrayDeque<String> ready = new ArrayDeque<>(new TreeSet<>(remaining.entrySet().stream()
                .filter(entry -> entry.getValue() == 0).map(Map.Entry::getKey).toList()));
        List<String> ordered = new ArrayList<>(dependencies.size());
        while (!ready.isEmpty()) {
            String dependency = ready.removeFirst();
            ordered.add(dependency);
            for (String dependent : dependents.get(dependency)) {
                int count = remaining.merge(dependent, -1, Integer::sum);
                if (count == 0) ready.addLast(dependent);
            }
        }
        if (ordered.size() != dependencies.size()) {
            Set<String> cycle = new TreeSet<>(dependencies.keySet());
            cycle.removeAll(ordered);
            throw new IllegalArgumentException("Cyclic dependencies: " + String.join(" -> ", cycle));
        }
        return List.copyOf(ordered);
    }
}
