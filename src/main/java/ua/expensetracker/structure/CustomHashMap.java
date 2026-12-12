package ua.expensetracker.structure;

import java.util.Objects;

/** Реалізує хеш-таблицю з ланцюжками та автоматичним збільшенням місткості. */
public final class CustomHashMap<K, V> {

    private static final int DEFAULT_CAPACITY = 16;
    private static final float LOAD_FACTOR = 0.75f;

    private Entry<K, V>[] buckets;
    private int size;
    private int threshold;

    /** Створює хеш-таблицю з типовою початковою місткістю. */
    public CustomHashMap() {
        this(DEFAULT_CAPACITY);
    }

    /** Створює хеш-таблицю з місткістю, округленою до степеня двійки. */
    @SuppressWarnings("unchecked")
    public CustomHashMap(int initialCapacity) {
        if (initialCapacity < 1) {
            throw new IllegalArgumentException("Initial capacity must be positive");
        }
        buckets = (Entry<K, V>[]) new Entry<?, ?>[tableSizeFor(initialCapacity)];
        threshold = Math.max(1, (int) (buckets.length * LOAD_FACTOR));
    }

    /** Додає пару ключ-значення або замінює значення наявного ключа. */
    public V put(K key, V value) {
        Objects.requireNonNull(key, "key");
        int index = index(key, buckets.length);
        for (Entry<K, V> entry = buckets[index]; entry != null; entry = entry.next) {
            if (entry.hash == spread(key.hashCode()) && Objects.equals(entry.key, key)) {
                V previous = entry.value;
                entry.value = value;
                return previous;
            }
        }
        buckets[index] = new Entry<>(spread(key.hashCode()), key, value, buckets[index]);
        size++;
        if (size > threshold) {
            resize();
        }
        return null;
    }

    /** Повертає значення за ключем або null, якщо ключ відсутній. */
    public V get(Object key) {
        if (key == null) {
            return null;
        }
        Entry<K, V> entry = find(key);
        return entry == null ? null : entry.value;
    }

    /** Перевіряє наявність ключа у хеш-таблиці. */
    public boolean containsKey(Object key) {
        return key != null && find(key) != null;
    }

    /** Видаляє пару за ключем і повертає її значення, якщо вона існувала. */
    public V remove(Object key) {
        if (key == null) {
            return null;
        }
        int hash = spread(key.hashCode());
        int index = hash & (buckets.length - 1);
        Entry<K, V> previous = null;
        Entry<K, V> current = buckets[index];
        while (current != null) {
            if (current.hash == hash && Objects.equals(current.key, key)) {
                if (previous == null) {
                    buckets[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    /** Повертає кількість пар у таблиці. */
    public int size() {
        return size;
    }

    /** Перевіряє, чи не містить таблиця жодної пари. */
    public boolean isEmpty() {
        return size == 0;
    }

    /** Видаляє всі пари з таблиці. */
    public void clear() {
        java.util.Arrays.fill(buckets, null);
        size = 0;
    }

    /** Знаходить вузол із заданим ключем у відповідному ланцюжку. */
    private Entry<K, V> find(Object key) {
        int hash = spread(key.hashCode());
        for (Entry<K, V> entry = buckets[hash & (buckets.length - 1)]; entry != null; entry = entry.next) {
            if (entry.hash == hash && Objects.equals(entry.key, key)) {
                return entry;
            }
        }
        return null;
    }

    /** Збільшує таблицю та переміщує наявні вузли до нових кошиків. */
    @SuppressWarnings("unchecked")
    private void resize() {
        if (buckets.length >= 1 << 30) {
            threshold = Integer.MAX_VALUE;
            return;
        }
        Entry<K, V>[] expanded = (Entry<K, V>[]) new Entry<?, ?>[buckets.length << 1];
        for (Entry<K, V> bucket : buckets) {
            Entry<K, V> entry = bucket;
            while (entry != null) {
                Entry<K, V> next = entry.next;
                int index = entry.hash & (expanded.length - 1);
                entry.next = expanded[index];
                expanded[index] = entry;
                entry = next;
            }
        }
        buckets = expanded;
        threshold = (int) (expanded.length * LOAD_FACTOR);
    }

    /** Розподіляє біти хешу для кращого вибору кошика. */
    private static int spread(int hash) {
        return hash ^ (hash >>> 16);
    }

    /** Обчислює індекс кошика для ключа в таблиці заданої довжини. */
    private static int index(Object key, int length) {
        return spread(key.hashCode()) & (length - 1);
    }

    /** Округлює місткість вгору до найближчого степеня двійки. */
    private static int tableSizeFor(int capacity) {
        int highest = Integer.highestOneBit(capacity - 1);
        if (highest >= 1 << 30) {
            return 1 << 30;
        }
        return Math.max(1, highest << 1);
    }

    /** Зберігає одну пару ключ-значення в ланцюжку хеш-таблиці. */
    private static final class Entry<K, V> {
        private final int hash;
        private final K key;
        private V value;
        private Entry<K, V> next;

        /** Створює вузол із хешем, ключем, значенням і наступним вузлом. */
        private Entry(int hash, K key, V value, Entry<K, V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
}
