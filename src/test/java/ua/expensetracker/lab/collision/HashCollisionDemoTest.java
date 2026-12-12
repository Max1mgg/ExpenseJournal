package ua.expensetracker.lab.collision;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.expensetracker.structure.CustomHashMap;

/** Перевіряє коректність хеш-таблиці, коли ключі мають однакові хеш-коди. */
class HashCollisionDemoTest {

    /** Переконується, що рівність розрізняє ключі навіть за наявності колізій. */
    @Test
    @DisplayName("Constant-hash categories remain distinguishable by equality")
    void collisionDoesNotBreakMapCorrectness() {
        CustomHashMap<HashCollisionDemo.BadHashCategory, Integer> map = new CustomHashMap<>(2);
        for (int index = 0; index < 100; index++) {
            map.put(new HashCollisionDemo.BadHashCategory("category-" + index), index);
        }

        assertThat(map.get(new HashCollisionDemo.BadHashCategory("category-42"))).isEqualTo(42);
        assertThat(map.size()).isEqualTo(100);
    }
}
