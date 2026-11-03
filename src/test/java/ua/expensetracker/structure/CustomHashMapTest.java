package ua.expensetracker.structure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CustomHashMapTest {

    @Test
    @DisplayName("Stores, replaces, and removes values by key")
    void supportsBasicOperations() {
        CustomHashMap<String, Integer> map = new CustomHashMap<>();

        assertThat(map.put("food", 1)).isNull();
        assertThat(map.put("food", 2)).isEqualTo(1);
        assertThat(map.get("food")).isEqualTo(2);
        assertThat(map.remove("food")).isEqualTo(2);
        assertThat(map.containsKey("food")).isFalse();
        assertThat(map.size()).isZero();
    }

    @Test
    @DisplayName("Resolves collisions by key equality")
    void resolvesHashCollisions() {
        CustomHashMap<CollisionKey, String> map = new CustomHashMap<>(2);
        CollisionKey first = new CollisionKey("first");
        CollisionKey second = new CollisionKey("second");
        map.put(first, "one");
        map.put(second, "two");

        assertThat(map.get(new CollisionKey("first"))).isEqualTo("one");
        assertThat(map.get(new CollisionKey("second"))).isEqualTo("two");
        assertThat(map.remove(new CollisionKey("first"))).isEqualTo("one");
        assertThat(map.get(second)).isEqualTo("two");
    }

    @Test
    @DisplayName("Resizes without losing entries")
    void resizesWhenLoadFactorIsExceeded() {
        CustomHashMap<Integer, Integer> map = new CustomHashMap<>(2);
        for (int i = 0; i < 100; i++) {
            map.put(i, i * 10);
        }

        assertThat(map.size()).isEqualTo(100);
        for (int i = 0; i < 100; i++) {
            assertThat(map.get(i)).isEqualTo(i * 10);
        }
    }

    @Test
    @DisplayName("Rejects null keys and initial capacities below one")
    void validatesInputs() {
        assertThatThrownBy(() -> new CustomHashMap<>(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CustomHashMap<>().put(null, "value"))
                .isInstanceOf(NullPointerException.class);
    }

    private record CollisionKey(String value) {
        @Override
        public int hashCode() {
            return 1;
        }
    }
}
