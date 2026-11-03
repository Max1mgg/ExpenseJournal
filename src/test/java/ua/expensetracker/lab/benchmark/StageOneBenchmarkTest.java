package ua.expensetracker.lab.benchmark;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StageOneBenchmarkTest {

    @Test
    @DisplayName("Linear search finds a value and reports absent values")
    void linearSearchReturnsIndexOrMinusOne() {
        assertThat(StageOneBenchmark.linearSearch(new int[] {4, 9, 2}, 9)).isEqualTo(1);
        assertThat(StageOneBenchmark.linearSearch(new int[] {4, 9, 2}, 7)).isEqualTo(-1);
        assertThat(StageOneBenchmark.linearSearch(new int[0], 7)).isEqualTo(-1);
    }

    @Test
    @DisplayName("Insertion sort orders negative, duplicate, and positive values")
    void insertionSortOrdersValues() {
        int[] values = {4, -1, 4, 0, -8};
        StageOneBenchmark.insertionSort(values);

        assertThat(values).containsExactly(-8, -1, 0, 4, 4);
    }

    @Test
    @DisplayName("Insertion sort supports empty and single-element inputs")
    void insertionSortSupportsSmallInputs() {
        int[] empty = {};
        int[] single = {1};
        StageOneBenchmark.insertionSort(empty);
        StageOneBenchmark.insertionSort(single);

        assertThat(empty).isEmpty();
        assertThat(single).containsExactly(1);
    }
}
