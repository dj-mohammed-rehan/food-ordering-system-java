/** MODULE 5: priority queue as a binary min-heap ordered by priority_score (lower = sooner). */
public class OrderHeap {

    public static final int MAX_ORDERS = 50;

    private final Order[] heap = new Order[MAX_ORDERS];
    private int size;

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < size; i++) heap[i] = null;
        size = 0;
    }

    public Order peek() {
        return size == 0 ? null : heap[0];
    }

    public Order at(int i) {
        return heap[i];
    }

    public boolean enqueue(Order ord) {
        if (size >= MAX_ORDERS) return false;
        int i = size++;
        heap[i] = ord;
        // percolate up
        while (i != 0 && heap[(i - 1) / 2].priorityScore > heap[i].priorityScore) {
            swap(i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
        return true;
    }

    private void swap(int a, int b) {
        Order t = heap[a];
        heap[a] = heap[b];
        heap[b] = t;
    }

    private void heapify(int idx) {
        int smallest = idx;
        int left = 2 * idx + 1;
        int right = 2 * idx + 2;
        if (left < size && heap[left].priorityScore < heap[smallest].priorityScore) smallest = left;
        if (right < size && heap[right].priorityScore < heap[smallest].priorityScore) smallest = right;
        if (smallest != idx) {
            swap(idx, smallest);
            heapify(smallest);
        }
    }

    public Order dequeue() {
        if (size <= 0) return null;
        if (size == 1) {
            Order only = heap[0];
            heap[0] = null;
            size--;
            return only;
        }
        Order top = heap[0];
        heap[0] = heap[size - 1];
        heap[size - 1] = null;
        size--;
        heapify(0);
        return top;
    }

    public int indexOf(Order ord) {
        for (int i = 0; i < size; i++) {
            if (heap[i] == ord) return i;
        }
        return -1;
    }

    private void siftUp(int idx) {
        while (idx > 0) {
            int parent = (idx - 1) / 2;
            if (heap[parent].priorityScore <= heap[idx].priorityScore) break;
            swap(parent, idx);
            idx = parent;
        }
    }

    /**
     * Remove an arbitrary order and keep the heap valid: the last leaf is moved into
     * the hole, then sifted down and up. Returns false when the order is not queued.
     */
    public boolean remove(Order ord) {
        int idx = indexOf(ord);
        if (idx < 0) return false;

        size--;
        if (idx == size) {
            heap[idx] = null;
            return true;
        }
        heap[idx] = heap[size];
        heap[size] = null;
        heapify(idx);
        siftUp(idx);
        return true;
    }
}
