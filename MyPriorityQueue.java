package complaintds;

import java.util.Comparator;

/**
 * Custom generic Priority Queue implemented as a binary MAX-heap on an array.
 * The Comparator decides ordering: the "greatest" element comes out first.
 * Used for: processing complaints in priority order (Emergency > High > Medium > Low),
 * with earlier complaints first on a tie.
 *
 * Syllabus: Data Structures Unit-5 (Priority Queue).
 */
public class MyPriorityQueue<T> {

    private Object[] heap;
    private int size;
    private final Comparator<T> comparator;

    public MyPriorityQueue(Comparator<T> comparator) {
        this.comparator = comparator;
        this.heap = new Object[16];
        this.size = 0;
    }

    /** Insert an element and bubble it up to keep the heap property. */
    public void add(T item) {
        if (size == heap.length) grow();
        heap[size] = item;
        siftUp(size);
        size++;
    }

    /** Remove and return the highest-priority element (null if empty). */
    @SuppressWarnings("unchecked")
    public T poll() {
        if (size == 0) return null;
        T root = (T) heap[0];
        size--;
        heap[0] = heap[size];
        heap[size] = null;
        siftDown(0);
        return root;
    }

    @SuppressWarnings("unchecked")
    public T peek() { return size == 0 ? null : (T) heap[0]; }

    public boolean isEmpty() { return size == 0; }

    public int size() { return size; }

    // ---- internal heap helpers ----

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (compare(i, parent) > 0) {
                swap(i, parent);
                i = parent;
            } else break;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1, right = 2 * i + 2, largest = i;
            if (left < size && compare(left, largest) > 0) largest = left;
            if (right < size && compare(right, largest) > 0) largest = right;
            if (largest == i) break;
            swap(i, largest);
            i = largest;
        }
    }

    @SuppressWarnings("unchecked")
    private int compare(int a, int b) {
        return comparator.compare((T) heap[a], (T) heap[b]);
    }

    private void swap(int a, int b) {
        Object t = heap[a]; heap[a] = heap[b]; heap[b] = t;
    }

    private void grow() {
        Object[] bigger = new Object[heap.length * 2];
        System.arraycopy(heap, 0, bigger, 0, heap.length);
        heap = bigger;
    }
}
