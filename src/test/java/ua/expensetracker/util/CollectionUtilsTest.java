package ua.expensetracker.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.expensetracker.lab.generics.TypeErasureDemo;

class CollectionUtilsTest {
    @Test
    void returnsWeekdaysAndCopiesUsingPecs() {
        List<Integer> numbers = List.of(1, 2, 3);
        List<Number> destination = new ArrayList<>();
        CollectionUtils.copy(numbers, destination);

        assertThat(CollectionUtils.weekdays()).containsExactlyInAnyOrder(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        assertThat(destination).containsExactly(1, 2, 3);
        assertThat(TypeErasureDemo.sameRuntimeClass()).isTrue();
    }
}
