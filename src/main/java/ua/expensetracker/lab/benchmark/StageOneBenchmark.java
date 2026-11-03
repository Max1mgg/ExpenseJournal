package ua.expensetracker.lab.benchmark;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.function.Supplier;
import ua.expensetracker.structure.CustomLinkedList;

/**
 * Reproducible, non-CI microbenchmarks for the data-structure lessons in stage 1.
 * Wall-clock results are illustrative only; use a dedicated harness such as JMH
 * before making production performance claims.
 */
public final class StageOneBenchmark {

    private static final int[] INPUT_SIZES = {1_000, 5_000, 10_000, 25_000, 50_000, 100_000};
    private static final int MAX_QUADRATIC_SORT_SIZE = 10_000;
    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASUREMENT_ROUNDS = 5;
    private static final long SEED = 0x5EEDL;
    private static volatile int benchmarkSink;

    private StageOneBenchmark() {
    }

    public static void main(String[] args) {
        benchmarkFrontRemoval();
        benchmarkLinearSearch();
        benchmarkQuadraticSort();
    }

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

    private static void benchmarkLinearSearch() {
        System.out.println("Linear search (last element; O(n)):");
        for (int size : INPUT_SIZES) {
            int[] values = sequence(size);
            int target = size - 1;
            long elapsed = medianTime(() -> benchmarkSink = linearSearch(values, target));
            System.out.printf("  n=%6d  %d ns%n", size, elapsed);
        }
    }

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

    static int linearSearch(int[] values, int target) {
        for (int index = 0; index < values.length; index++) {
            if (values[index] == target) {
                return index;
            }
        }
        return -1;
    }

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

    private static int[] sequence(int size) {
        int[] values = new int[size];
        for (int index = 0; index < size; index++) {
            values[index] = index;
        }
        return values;
    }

    private static int[] randomValues(int size) {
        Random random = new Random(SEED + size);
        int[] values = new int[size];
        for (int index = 0; index < size; index++) {
            values[index] = random.nextInt();
        }
        return values;
    }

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

    private static long toMillis(long nanos) {
        return nanos / 1_000_000;
    }
}
