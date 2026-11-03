package ua.expensetracker.structure;

import java.util.Objects;

/**
 * Separate-chaining hash map with automatic resizing.
 * Null keys are not supported; null values are allowed.
 * This collection is not thread-safe.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class CustomHashMap<K, V> {

    private static final int DEFAULT_CAPACITY = 16;
    private static final float LOAD_FACTOR = 0.75f;

    private Entry<K, V>[] buckets;
    private int size;
    private int threshold;

    public CustomHashMap() {
        this(DEFAULT_CAPACITY);
    }

    @SuppressWarnings("unchecked")
    public CustomHashMap(int initialCapacity) {
        if (initialCapacity < 1) {
            throw new IllegalArgumentException("Initial capacity must be positive");
        }
        buckets = (Entry<K, V>[]) new Entry<?, ?>[tableSizeFor(initialCapacity)];
        threshold = Math.max(1, (int) (buckets.length * LOAD_FACTOR));
    }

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

    public V get(Object key) {
        if (key == null) {
            return null;
        }
        Entry<K, V> entry = find(key);
        return entry == null ? null : entry.value;
    }

    public boolean containsKey(Object key) {
        return key != null && find(key) != null;
    }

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

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        java.util.Arrays.fill(buckets, null);
        size = 0;
    }

    private Entry<K, V> find(Object key) {
        int hash = spread(key.hashCode());
        for (Entry<K, V> entry = buckets[hash & (buckets.length - 1)]; entry != null; entry = entry.next) {
            if (entry.hash == hash && Objects.equals(entry.key, key)) {
                return entry;
            }
        }
        return null;
    }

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

    private static int spread(int hash) {
        return hash ^ (hash >>> 16);
    }

    private static int index(Object key, int length) {
        return spread(key.hashCode()) & (length - 1);
    }

    private static int tableSizeFor(int capacity) {
        int highest = Integer.highestOneBit(capacity - 1);
        if (highest >= 1 << 30) {
            return 1 << 30;
        }
        return Math.max(1, highest << 1);
    }

    private static final class Entry<K, V> {
        private final int hash;
        private final K key;
        private V value;
        private Entry<K, V> next;

        private Entry(int hash, K key, V value, Entry<K, V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }
}
