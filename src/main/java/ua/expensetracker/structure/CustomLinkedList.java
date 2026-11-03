package ua.expensetracker.structure;

import java.util.AbstractCollection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Doubly linked list with an optional fixed capacity.
 * When full, appending an element evicts the oldest (first) element.
 * The default capacity of 20 is intended for a recent-actions history.
 * This collection is not thread-safe.
 *
 * @param <E> element type
 */
public final class CustomLinkedList<E> extends AbstractCollection<E> {

    public static final int DEFAULT_CAPACITY = 20;

    private final int capacity;
    private Node<E> first;
    private Node<E> last;
    private int size;

    public CustomLinkedList() {
        this(DEFAULT_CAPACITY);
    }

    public CustomLinkedList(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    /** Appends, evicting the oldest item if the list is full. */
    @Override
    public boolean add(E element) {
        addLast(element);
        return true;
    }

    public void addFirst(E element) {
        Node<E> node = new Node<>(element);
        linkFirst(node);
        enforceCapacity();
    }

    public void addLast(E element) {
        Node<E> node = new Node<>(element);
        linkLast(node);
        enforceCapacity();
    }

    Handle<E> addLastAndGetHandle(E element) {
        Node<E> node = new Node<>(element);
        Handle<E> handle = new Handle<>(this, node);
        node.handle = handle;
        linkLast(node);
        enforceCapacity();
        return handle;
    }

    void moveToLast(Handle<E> handle) {
        Node<E> node = requireNode(handle);
        if (node == last) {
            return;
        }
        unlinkLinks(node);
        linkLastLinks(node);
    }

    E remove(Handle<E> handle) {
        return unlink(requireNode(handle));
    }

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

    public E get(int index) {
        checkElementIndex(index);
        return nodeAt(index).value;
    }

    public E remove(int index) {
        checkElementIndex(index);
        return unlink(nodeAt(index));
    }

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

    public E removeFirst() {
        if (first == null) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(first);
    }

    public E removeLast() {
        if (last == null) {
            throw new NoSuchElementException("List is empty");
        }
        return unlink(last);
    }

    public E first() {
        if (first == null) {
            throw new NoSuchElementException("List is empty");
        }
        return first.value;
    }

    public E last() {
        if (last == null) {
            throw new NoSuchElementException("List is empty");
        }
        return last.value;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void clear() {
        first = null;
        last = null;
        size = 0;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> next = first;
            private Node<E> lastReturned;

            @Override
            public boolean hasNext() {
                return next != null;
            }

            @Override
            public E next() {
                if (next == null) {
                    throw new NoSuchElementException();
                }
                lastReturned = next;
                next = next.next;
                return lastReturned.value;
            }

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

    private void enforceCapacity() {
        if (size > capacity) {
            unlink(first);
        }
    }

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

    private void linkLast(Node<E> node) {
        linkLastLinks(node);
        size++;
    }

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

    private Node<E> requireNode(Handle<E> handle) {
        Objects.requireNonNull(handle, "handle");
        if (handle.owner != this || handle.node == null) {
            throw new IllegalArgumentException("Handle does not refer to an element in this list");
        }
        return handle.node;
    }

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

    private void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    private void checkPositionIndex(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    private static final class Node<E> {
        private E value;
        private Node<E> previous;
        private Node<E> next;
        private Handle<E> handle;

        private Node(E value) {
            this.value = value;
        }
    }

    static final class Handle<E> {
        private final CustomLinkedList<E> owner;
        private Node<E> node;

        private Handle(CustomLinkedList<E> owner, Node<E> node) {
            this.owner = owner;
            this.node = node;
        }
    }
}
