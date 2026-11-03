package ua.expensetracker.structure;

import java.util.Objects;

/** Least-recently-used cache with O(1) average-time lookup and recency updates. */
public final class LRUCache<K, V> {

    public static final int DEFAULT_CAPACITY = 5;

    private final int capacity;
    private final CustomHashMap<K, Entry<K, V>> entries;
    private final CustomLinkedList<Entry<K, V>> recency;

    public LRUCache() {
        this(DEFAULT_CAPACITY);
    }

    public LRUCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        entries = new CustomHashMap<>(capacity);
        recency = new CustomLinkedList<>(capacity);
    }

    public V get(K key) {
        Objects.requireNonNull(key, "key");
        Entry<K, V> entry = entries.get(key);
        if (entry == null) {
            return null;
        }
        recency.moveToLast(entry.orderHandle);
        return entry.value;
    }

    public boolean containsKey(K key) {
        Objects.requireNonNull(key, "key");
        return entries.containsKey(key);
    }

    public void put(K key, V value) {
        Objects.requireNonNull(key, "key");
        Entry<K, V> existing = entries.get(key);
        if (existing != null) {
            existing.value = value;
            recency.moveToLast(existing.orderHandle);
            return;
        }

        if (entries.size() == capacity) {
            Entry<K, V> leastRecent = recency.removeFirst();
            entries.remove(leastRecent.key);
        }
        Entry<K, V> added = new Entry<>(key, value);
        entries.put(key, added);
        added.orderHandle = recency.addLastAndGetHandle(added);
    }

    public V remove(K key) {
        Objects.requireNonNull(key, "key");
        Entry<K, V> removed = entries.remove(key);
        if (removed == null) {
            return null;
        }
        recency.remove(removed.orderHandle);
        return removed.value;
    }

    public int size() {
        return entries.size();
    }

    public int capacity() {
        return capacity;
    }

    public void clear() {
        entries.clear();
        recency.clear();
    }

    private static final class Entry<K, V> {
        private final K key;
        private V value;
        private CustomLinkedList.Handle<Entry<K, V>> orderHandle;

        private Entry(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
}
