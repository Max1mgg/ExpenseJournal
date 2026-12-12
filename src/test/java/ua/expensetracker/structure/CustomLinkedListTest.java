package ua.expensetracker.structure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Перевіряє операції двобічного списку з обмеженою місткістю. */
class CustomLinkedListTest {
    /** Перевіряє, що вставлення на початок вилучає останній елемент переповненого списку. */
    @Test
    void addFirstEvictsLastWhenAtCapacity() {
        CustomLinkedList<Integer> list = new CustomLinkedList<>(2);
        list.add(1);
        list.add(2);

        list.addFirst(0);

        assertThat(list).containsExactly(0, 1);
    }

    /** Переконується, що після переповнення список зберігає найновіші елементи. */
    @Test
    @DisplayName("Keeps only the newest entries when its capacity is exceeded")
    void evictsOldestEntryAtCapacity() {
        CustomLinkedList<Integer> history = new CustomLinkedList<>(3);
        history.add(1);
        history.add(2);
        history.add(3);
        history.add(4);

        assertThat(history).containsExactly(2, 3, 4);
        assertThat(history.capacity()).isEqualTo(3);
    }

    /** Перевіряє стандартну місткість списку та вилучення найстарших елементів. */
    @Test
    @DisplayName("Uses a default history capacity of twenty")
    void defaultsToHistoryCapacity() {
        CustomLinkedList<Integer> history = new CustomLinkedList<>();
        for (int value = 0; value < 25; value++) {
            history.add(value);
        }

        assertThat(history.capacity()).isEqualTo(20);
        assertThat(history).hasSize(20).startsWith(5);
    }

    /** Перевіряє доступ, вставлення та видалення елементів за індексом. */
    @Test
    @DisplayName("Supports indexed access, insertion, and removal")
    void supportsListOperations() {
        CustomLinkedList<String> values = new CustomLinkedList<>();
        values.add("a");
        values.add("c");
        values.add(1, "b");

        assertThat(values.get(1)).isEqualTo("b");
        assertThat(values.remove(1)).isEqualTo("b");
        assertThat(values).containsExactly("a", "c");
    }

    /** Перевіряє операції додавання та вилучення з обох кінців списку. */
    @Test
    @DisplayName("Supports efficient deque operations used by the LRU cache")
    void supportsDequeOperations() {
        CustomLinkedList<String> values = new CustomLinkedList<>(4);
        values.addFirst("b");
        values.addFirst("a");
        values.addLast("c");

        assertThat(values.removeFirst()).isEqualTo("a");
        assertThat(values.removeLast()).isEqualTo("c");
        assertThat(values.remove("b")).isTrue();
        assertThat(values).isEmpty();
    }

    /** Перевіряє переміщення та видалення вузлів за внутрішніми дескрипторами. */
    @Test
    @DisplayName("Moves and removes elements through constant-time internal handles")
    void supportsInternalHandles() {
        CustomLinkedList<String> values = new CustomLinkedList<>(4);
        CustomLinkedList.Handle<String> first = values.addLastAndGetHandle("a");
        values.add("b");
        values.moveToLast(first);

        assertThat(values).containsExactly("b", "a");
        assertThat(values.remove(first)).isEqualTo("a");
        assertThatThrownBy(() -> values.moveToLast(first))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** Перевіряє відхилення недопустимої місткості й індексів. */
    @Test
    @DisplayName("Rejects invalid capacities and indices")
    void validatesCapacityAndIndices() {
        assertThatThrownBy(() -> new CustomLinkedList<>(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CustomLinkedList<>().get(0))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> new CustomLinkedList<>().removeFirst())
                .isInstanceOf(NoSuchElementException.class);
    }

    /** Перевіряє порядок обходу ітератора та помилку після вичерпання елементів. */
    @Test
    @DisplayName("Iterator follows insertion order and rejects exhausted reads")
    void iteratorFollowsInsertionOrder() {
        CustomLinkedList<Integer> values = new CustomLinkedList<>(5);
        values.add(2);
        values.add(1);
        Iterator<Integer> iterator = values.iterator();

        assertThat(iterator).toIterable().containsExactly(2, 1);
        assertThatThrownBy(iterator::next).isInstanceOf(NoSuchElementException.class);
    }

    /** Перевіряє відповідність результатів стандартному ArrayList для звичайних операцій. */
    @Test
    @DisplayName("Matches ArrayList for a sequence of ordinary list operations")
    void matchesArrayListForOperations() {
        CustomLinkedList<Integer> actual = new CustomLinkedList<>(100);
        ArrayList<Integer> expected = new ArrayList<>();
        for (int value = 0; value < 20; value++) {
            actual.add(value);
            expected.add(value);
        }
        actual.remove(4);
        expected.remove(4);
        actual.add(4, 99);
        expected.add(4, 99);

        assertThat(actual).containsExactlyElementsOf(expected);
    }

    /** Перевіряє збереження індексного вставлення, коли обмежений список заповнений. */
    @Test
    @DisplayName("Preserves indexed insertion when the bounded list is full")
    void preservesIndexedInsertionAtCapacity() {
        CustomLinkedList<Integer> values = new CustomLinkedList<>(3);
        values.add(1);
        values.add(2);
        values.add(3);
        values.add(0, 0);

        assertThat(values).containsExactly(0, 1, 2);
    }
}
