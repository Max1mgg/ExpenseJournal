package ua.expensetracker.lab.collision;

import java.util.ArrayList;
import java.util.List;
import ua.expensetracker.structure.CustomHashMap;

/** Демонструє вплив навмисно однакового хеш-коду на пошук у хеш-таблиці. */
public final class HashCollisionDemo {

    private static final int WARMUP_ROUNDS = 2;
    private static final int MEASUREMENT_ROUNDS = 5;
    private static volatile Integer lookupSink;

    /** Забороняє створювати екземпляри класу з демонстраційним сценарієм. */
    private HashCollisionDemo() {
    }

    /** Створює ключі з колізіями, вимірює пошук і виводить результати. */
    public static void main(String[] args) {
        int[] sizes = {100, 1_000, 5_000, 10_000};
        System.out.println("Constant hashCode collision experiment (illustrative timings):");
        for (int size : sizes) {
            List<BadHashCategory> categories = new ArrayList<>(size);
            CustomHashMap<BadHashCategory, Integer> map = new CustomHashMap<>(size);
            for (int index = 0; index < size; index++) {
                BadHashCategory category = new BadHashCategory("category-" + index);
                categories.add(category);
                map.put(category, index);
            }
            // The first inserted key sits at the tail of the collision chain.
            BadHashCategory target = categories.get(0);
            long elapsed = medianLookupTime(map, target);
            System.out.printf("  n=%5d  lookup median=%d ns  result=%d%n",
                    size, elapsed, lookupSink);
        }
    }

    /** Повертає медіанний час пошуку ключа з урахуванням прогріву. */
    private static long medianLookupTime(CustomHashMap<BadHashCategory, Integer> map,
                                         BadHashCategory target) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            lookupSink = map.get(target);
        }
        long[] samples = new long[MEASUREMENT_ROUNDS];
        for (int round = 0; round < MEASUREMENT_ROUNDS; round++) {
            long start = System.nanoTime();
            lookupSink = map.get(target);
            samples[round] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(samples);
        return samples[samples.length / 2];
    }

    /** Моделює навчальний ключ із навмисно некоректним хеш-кодом для демонстрації колізій. */
    static final class BadHashCategory {
        private final String name;

        /** Створює ключ із заданою назвою. */
        BadHashCategory(String name) {
            this.name = name;
        }

        /** Порівнює демонстраційні ключі за назвою. */
        @Override
        public boolean equals(Object other) {
            return other instanceof BadHashCategory category && name.equals(category.name);
        }

        /** Повертає сталий хеш-код для створення колізій. */
        @Override
        public int hashCode() {
            return 1;
        }
    }
}
