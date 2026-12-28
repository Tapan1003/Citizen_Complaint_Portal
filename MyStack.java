package complaintds;

/**
 * Custom generic Stack (LIFO) implemented with a singly linked node chain.
 * Used for: Admin "undo last action".
 *
 * Syllabus: Data Structures Unit-2 (Stack: push, pop, peek).
 */
public class MyStack<T> {

    private static class Node<T> {
        T data;
        Node<T> next;
        Node(T data, Node<T> next) { this.data = data; this.next = next; }
    }

    private Node<T> top;
    private int size;

    /** Push an element on top of the stack. */
    public void push(T item) {
        top = new Node<>(item, top);
        size++;
    }

    /** Remove and return the top element (null if empty). */
    public T pop() {
        if (isEmpty()) return null;
        T data = top.data;
        top = top.next;
        size--;
        return data;
    }

    /** Look at the top element without removing it. */
    public T peek() {
        return isEmpty() ? null : top.data;
    }

    public boolean isEmpty() { return top == null; }

    public int size() { return size; }
}
