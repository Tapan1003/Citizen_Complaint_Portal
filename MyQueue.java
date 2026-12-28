package complaintds;

/**
 * Custom generic Queue (FIFO) implemented with linked nodes and front/rear pointers.
 * Used for: showing the servicing order of complaints in a batch.
 *
 * Syllabus: Data Structures Unit-4 (Queue: enqueue, dequeue).
 */
public class MyQueue<T> {

    private static class Node<T> {
        T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    private Node<T> front;
    private Node<T> rear;
    private int size;

    /** Add an element at the rear. */
    public void enqueue(T item) {
        Node<T> node = new Node<>(item);
        if (rear == null) {
            front = rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
        size++;
    }

    /** Remove and return the front element (null if empty). */
    public T dequeue() {
        if (isEmpty()) return null;
        T data = front.data;
        front = front.next;
        if (front == null) rear = null;
        size--;
        return data;
    }

    public T peek() { return isEmpty() ? null : front.data; }

    public boolean isEmpty() { return front == null; }

    public int size() { return size; }
}
