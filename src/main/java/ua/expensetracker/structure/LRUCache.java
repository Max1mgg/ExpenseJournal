package ua.expensetracker.structure;

import java.util.Objects;

/** Реалізує кеш обмеженої місткості з вилученням найдавніше використаного запису. */
public final class LRUCache<K, V> {

    public static final int DEFAULT_CAPACITY = 5;

    private final int capacity;
    private final CustomHashMap<K, Entry<K, V>> entries;
    private final CustomLinkedList<Entry<K, V>> recency;

    /** Створює кеш із типовою місткістю. */
    public LRUCache() {
        this(DEFAULT_CAPACITY);
    }

    /** Створює кеш із заданою додатною місткістю. */
    public LRUCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        entries = new CustomHashMap<>(capacity);
        recency = new CustomLinkedList<>(capacity);
    }

    /** Повертає значення за ключем і позначає його нещодавно використаним. */
    public V get(K key) {
        Objects.requireNonNull(key, "key");
        Entry<K, V> entry = entries.get(key);
        if (entry == null) {
            return null;
        }
        recency.moveToLast(entry.orderHandle);
        return entry.value;
    }

    /** Перевіряє наявність ключа в кеші. */
    public boolean containsKey(K key) {
        Objects.requireNonNull(key, "key");
        return entries.containsKey(key);
    }

    /** Додає або оновлює пару та вилучає найдавнішу при переповненні кешу. */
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

    /** Видаляє пару за ключем і повертає її значення, якщо воно було. */
    public V remove(K key) {
        Objects.requireNonNull(key, "key");
        Entry<K, V> removed = entries.remove(key);
        if (removed == null) {
            return null;
        }
        recency.remove(removed.orderHandle);
        return removed.value;
    }

    /** Повертає кількість елементів у кеші. */
    public int size() {
        return entries.size();
    }

    /** Повертає максимальну кількість елементів у кеші. */
    public int capacity() {
        return capacity;
    }

    /** Видаляє всі пари з кешу. */
    public void clear() {
        entries.clear();
        recency.clear();
    }

    /** Зберігає ключ, значення та посилання на порядок використання запису. */
    private static final class Entry<K, V> {
        private final K key;
        private V value;
        private CustomLinkedList.Handle<Entry<K, V>> orderHandle;

        /** Створює запис кешу для ключа та значення. */
        private Entry(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
}
