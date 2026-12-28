package complaintds;

import java.util.Iterator;

/**
 * Custom generic Singly Linked List.
 * Used for: complaint status timeline / history and inquiry message threads.
 * Implements Iterable so it can be used in a for-each loop.
 *
 * Syllabus: Data Structures Unit-6 (Singly Linked List: insert, traverse).
 */
public class MyLinkedList<T> implements Iterable<T> {

    private static class Node<T> {
        T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    /** Append an element at the end of the list. */
    public void add(T item) {
        Node<T> node = new Node<>(item);
        if (head == null) {
            head = tail = node;
        } else {
            tail.next = node;
            tail = node;
        }
        size++;
    }

    /** Return the element at the given index (0-based). */
    public T get(int index) {
        if (index < 0 || index >= size) return null;
        Node<T> cur = head;
        for (int i = 0; i < index; i++) cur = cur.next;
        return cur.data;
    }

    public boolean isEmpty() { return head == null; }

    public int size() { return size; }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private Node<T> cur = head;
            @Override public boolean hasNext() { return cur != null; }
            @Override public T next() {
                T data = cur.data;
                cur = cur.next;
                return data;
            }
        };
    }
}
