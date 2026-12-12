package ua.expensetracker.structure;

import java.util.AbstractCollection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/** Реалізує двобічний список фіксованої місткості, який вилучає найстарший елемент при переповненні. */
public final class CustomLinkedList<E> extends AbstractCollection<E> {

    public static final int DEFAULT_CAPACITY = 20;

    private final int capacity;
    private Node<E> first;
    private Node<E> last;
    private int size;

    /** Створює список із типовою місткістю. */
    public CustomLinkedList() {
        this(DEFAULT_CAPACITY);
    }

    /** Створює список із заданою додатною місткістю. */
    public CustomLinkedList(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    /** Повертає максимальну місткість списку. */
    public int capacity() {
        return capacity;
    }

    /** Додає елемент у кінець і вилучає найстарший, якщо список переповнений. */
    @Override
    public boolean add(E element) {
        addLast(element);
        return true;
    }

    /** Додає елемент на початок і дотримується обмеження місткості. */
    public void addFirst(E element) {
        Node<E> node = new Node<>(element);
        linkFirst(node);
        if (size > capacity) {
            unlink(last);
        }
    }

    /** Додає елемент у кінець і дотримується обмеження місткості. */
    public void addLast(E element) {
        Node<E> node = new Node<>(element);
        linkLast(node);
        enforceCapacity();
    }

    /** Додає елемент у кінець і повертає дескриптор для швидкого доступу до нього. */
    Handle<E> addLastAndGetHandle(E element) {
        Node<E> node = new Node<>(element);
        Handle<E> handle = new Handle<>(this, node);
        node.handle = handle;
        linkLast(node);
        enforceCapacity();
        return handle;
    }

    /** Переміщує елемент, знайдений за дескриптором, у кінець списку. */
    void moveToLast(Handle<E> handle) {
        Node<E> node = requireNode(handle);
        if (node == last) {
            return;
        }
        unlinkLinks(node);
        linkLastLinks(node);
    }

    /** Вилучає елемент, на який посилається дескриптор. */
    E remove(Handle<E> handle) {
        return unlink(requireNode(handle));
    }

    /** Вставляє елемент за індексом і зберігає обмеження місткості. */
    public void add(int index, E element) {
        checkPositionIndex(index);
        if (index == size) {
            addLast(element);
        } else {
            if (size == capacity) {
                unlink(last);
            }
            Node<E> node = new Node<>(element);
            if (index == size) {
                linkLast(node);
            } else {
                linkBefore(node, nodeAt(index));
            }
        }
    }

    /** Повертає елемент за індексом. */
    public E get(int index) {
        checkElementIndex(index);
        return nodeAt(index).value;
    }

    /** Вилучає та повертає елемент за індексом. */
    public E remove(int index) {
        checkElementIndex(index);
        return unlink(nodeAt(index));
    }

    /** Вилучає перший елемент, рівний переданому значенню. */
    @Override
    public boolean remove(Object value) {
        for (Node<E> node = first; node != null; node = node.next) {
            if (Objects.equals(node.value, value)) {
                unlink(node);
                return true;
            }
        }
        return false;
    }

    /** Вилучає та повертає перший елемент списку. */
    public E removeFirst() {
        if (first == null) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(first);
    }

    /** Вилучає та повертає останній елемент списку. */
    public E removeLast() {
        if (last == null) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(last);
    }

    /** Повертає перший елемент списку. */
    public E first() {
        if (first == null) {
            throw new NoSuchElementException("List is empty");
        }
        return first.value;
    }

    /** Повертає останній елемент списку. */
    public E last() {
        if (last == null) {
            throw new NoSuchElementException("List is empty");
        }
        return last.value;
    }

    /** Повертає кількість елементів у списку. */
    @Override
    public int size() {
        return size;
    }

    /** Вилучає всі елементи зі списку. */
    @Override
    public void clear() {
        first = null;
        last = null;
        size = 0;
    }

    /** Повертає ітератор, який обходить список від початку до кінця. */
    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> next = first;
            private Node<E> lastReturned;

            /** Перевіряє, чи залишилися елементи для обходу. */
            @Override
            public boolean hasNext() {
                return next != null;
            }

            /** Повертає наступний елемент або повідомляє про завершення обходу. */
            @Override
            public E next() {
                if (next == null) {
                    throw new NoSuchElementException();
                }
                lastReturned = next;
                next = next.next;
                return lastReturned.value;
            }

            /** Вилучає останній елемент, повернутий цим ітератором. */
            @Override
            public void remove() {
                if (lastReturned == null) {
                    throw new IllegalStateException("next() must be called before remove()");
                }
                CustomLinkedList.this.unlink(lastReturned);
                lastReturned = null;
            }
        };
    }

    /** Вилучає найстарший елемент, якщо список перевищив місткість. */
    private void enforceCapacity() {
        if (size > capacity) {
            unlink(first);
        }
    }

    /** Додає вузол перед поточним першим елементом. */
    private void linkFirst(Node<E> node) {
        Node<E> oldFirst = first;
        node.next = oldFirst;
        first = node;
        if (oldFirst == null) {
            last = node;
        } else {
            oldFirst.previous = node;
        }
        size++;
    }

    /** Додає вузол у кінець і збільшує розмір списку. */
    private void linkLast(Node<E> node) {
        linkLastLinks(node);
        size++;
    }

    /** Вставляє вузол у кінець, оновлюючи лише посилання. */
    private void linkLastLinks(Node<E> node) {
        Node<E> oldLast = last;
        node.previous = oldLast;
        node.next = null;
        last = node;
        if (oldLast == null) {
            first = node;
        } else {
            oldLast.next = node;
        }
    }

    /** Вставляє вузол безпосередньо перед заданим наступником. */
    private void linkBefore(Node<E> node, Node<E> successor) {
        Node<E> predecessor = successor.previous;
        node.previous = predecessor;
        node.next = successor;
        successor.previous = node;
        if (predecessor == null) {
            first = node;
        } else {
            predecessor.next = node;
        }
        size++;
    }

    /** Від’єднує вузол і повертає його значення. */
    private E unlink(Node<E> node) {
        unlinkLinks(node);
        size--;
        E value = node.value;
        if (node.handle != null) {
            node.handle.node = null;
        }
        node.value = null;
        node.previous = null;
        node.next = null;
        return value;
    }

    /** Вилучає вузол із ланцюжка, не змінюючи лічильник розміру. */
    private void unlinkLinks(Node<E> node) {
        Node<E> predecessor = node.previous;
        Node<E> successor = node.next;
        if (predecessor == null) {
            first = successor;
        } else {
            predecessor.next = successor;
        }
        if (successor == null) {
            last = predecessor;
        } else {
            successor.previous = predecessor;
        }
    }

    /** Перевіряє, що дескриптор належить цьому списку та ще посилається на вузол. */
    private Node<E> requireNode(Handle<E> handle) {
        Objects.requireNonNull(handle, "handle");
        if (handle.owner != this || handle.node == null) {
            throw new IllegalArgumentException("Handle does not refer to an element in this list");
        }
        return handle.node;
    }

    /** Знаходить вузол за індексом, починаючи з найближчого кінця списку. */
    private Node<E> nodeAt(int index) {
        if (index < size / 2) {
            Node<E> node = first;
            for (int current = 0; current < index; current++) {
                node = node.next;
            }
            return node;
        }
        Node<E> node = last;
        for (int current = size - 1; current > index; current--) {
            node = node.previous;
        }
        return node;
    }

    /** Перевіряє, що індекс посилається на наявний елемент. */
    private void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    /** Перевіряє індекс позиції, куди можна вставити елемент. */
    private void checkPositionIndex(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    /** Зберігає елемент списку та посилання на сусідні вузли. */
    private static final class Node<E> {
        private E value;
        private Node<E> previous;
        private Node<E> next;
        private Handle<E> handle;

        /** Створює вузол для переданого значення. */
        private Node(E value) {
            this.value = value;
        }
    }

    /** Дозволяє знайти вузол списку без повторного пошуку за значенням. */
    static final class Handle<E> {
        private final CustomLinkedList<E> owner;
        private Node<E> node;

        /** Створює дескриптор вузла та списку-власника. */
        private Handle(CustomLinkedList<E> owner, Node<E> node) {
            this.owner = owner;
            this.node = node;
        }
    }
}
