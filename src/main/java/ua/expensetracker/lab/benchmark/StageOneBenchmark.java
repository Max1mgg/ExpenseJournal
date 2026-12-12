package ua.expensetracker.lab.benchmark;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.function.Supplier;
import ua.expensetracker.structure.CustomLinkedList;

/** Демонструє відтворювані мікровимірювання навчальних алгоритмів без претензій на production-бенчмаркінг. */
public final class StageOneBenchmark {

    private static final int[] INPUT_SIZES = {1_000, 5_000, 10_000, 25_000, 50_000, 100_000};
    private static final int MAX_QUADRATIC_SORT_SIZE = 10_000;
    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASUREMENT_ROUNDS = 5;
    private static final long SEED = 0x5EEDL;
    private static volatile int benchmarkSink;

    /** Забороняє створювати екземпляри класу зі статичними сценаріями вимірювання. */
    private StageOneBenchmark() {
    }

    /** Запускає демонстраційні вимірювання операцій і сортування. */
    public static void main(String[] args) {
        benchmarkFrontRemoval();
        benchmarkLinearSearch();
        benchmarkQuadraticSort();
    }

    /** Порівнює час вилучення всіх елементів зі зв’язного списку та ArrayList. */
    private static void benchmarkFrontRemoval() {
        int operations = 50_000;
        long linkedNanos = medianTimeWithSetup(() -> {
            CustomLinkedList<Integer> list = new CustomLinkedList<>(operations + 1);
            for (int i = 0; i < operations; i++) {
                list.add(i);
            }
            return () -> {
                for (int i = 0; i < operations; i++) {
                    list.removeFirst();
                }
                benchmarkSink = list.size();
            };
        });
        long arrayNanos = medianTimeWithSetup(() -> {
            ArrayList<Integer> list = new ArrayList<>(operations);
            for (int i = 0; i < operations; i++) {
                list.add(i);
            }
            return () -> {
                for (int i = 0; i < operations; i++) {
                    list.remove(0);
                }
                benchmarkSink = list.size();
            };
        });
        System.out.printf("Front removal (%d items; median of %d rounds): linked=%d ms, ArrayList=%d ms%n",
                operations, MEASUREMENT_ROUNDS, toMillis(linkedNanos), toMillis(arrayNanos));
    }

    /** Вимірює лінійний пошук останнього елемента для різних розмірів масиву. */
    private static void benchmarkLinearSearch() {
        System.out.println("Linear search (last element; O(n)):");
        for (int size : INPUT_SIZES) {
            int[] values = sequence(size);
            int target = size - 1;
            long elapsed = medianTime(() -> benchmarkSink = linearSearch(values, target));
            System.out.printf("  n=%6d  %d ns%n", size, elapsed);
        }
    }

    /** Вимірює сортування вставками для підтримуваних розмірів масиву. */
    private static void benchmarkQuadraticSort() {
        System.out.println("Insertion sort (O(n^2)); intentionally capped at 10,000 items:");
        for (int size : INPUT_SIZES) {
            if (size > MAX_QUADRATIC_SORT_SIZE) {
                System.out.printf("  n=%6d  skipped (quadratic workload cap=%d)%n",
                        size, MAX_QUADRATIC_SORT_SIZE);
                continue;
            }
            int[] source = randomValues(size);
            long elapsed = medianTime(() -> {
                int[] sorted = Arrays.copyOf(source, source.length);
                insertionSort(sorted);
                benchmarkSink = sorted[0];
            });
            System.out.printf("  n=%6d  %d ms%n", size, toMillis(elapsed));
        }
    }

    /** Знаходить цільове значення послідовним переглядом масиву. */
    static int linearSearch(int[] values, int target) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == target) {
                return index;
            }
        }
        return -1;
    }

    /** Сортує масив цілих чисел алгоритмом вставок на місці. */
    static void insertionSort(int[] values) {
        for (int index = 1; index < values.length; index++) {
            int value = values[index];
            int insertionPoint = index - 1;
            while (insertionPoint >= 0 && values[insertionPoint] > value) {
                values[insertionPoint + 1] = values[insertionPoint];
                insertionPoint--;
            }
            values[insertionPoint + 1] = value;
        }
    }

    /** Створює масив послідовних чисел від нуля до заданого розміру. */
    private static int[] sequence(int size) {
        int[] values = new int[size];
        for (int index = 0; index < size; index++) {
            values[index] = index;
        }
        return values;
    }

    /** Створює детермінований масив псевдовипадкових чисел. */
    private static int[] randomValues(int size) {
        Random random = new Random(SEED + size);
        int[] values = new int[size];
        for (int index = 0; index < size; index++) {
            values[index] = random.nextInt();
        }
        return values;
    }

    /** Виконує прогрів і повертає медіанний час кількох вимірювань. */
    private static long medianTime(Runnable operation) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            operation.run();
        }
        long[] samples = new long[MEASUREMENT_ROUNDS];
        for (int round = 0; round < MEASUREMENT_ROUNDS; round++) {
            long start = System.nanoTime();
            operation.run();
            samples[round] = System.nanoTime() - start;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    /** Створює окрему операцію для кожного прогріву та вимірювання часу. */
    private static long medianTimeWithSetup(Supplier<Runnable> operationFactory) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            operationFactory.get().run();
        }
        long[] samples = new long[MEASUREMENT_ROUNDS];
        for (int round = 0; round < MEASUREMENT_ROUNDS; round++) {
            Runnable operation = operationFactory.get();
            long start = System.nanoTime();
            operation.run();
            samples[round] = System.nanoTime() - start;
        }
        Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    /** Перетворює наносекунди на цілі мілісекунди. */
    private static long toMillis(long nanos) {
        return nanos / 1_000_000;
    }
}
