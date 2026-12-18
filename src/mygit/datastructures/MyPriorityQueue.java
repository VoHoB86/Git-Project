package mygit.datastructures;

public class MyPriorityQueue<V> {

    private class Node {

        V value;
        int priority;

        Node(V value, int priority) {
            this.value = value;
            this.priority = priority;
        }
    }

    private MyArrayList<Node> heap;

    public MyPriorityQueue() {
        heap = new MyArrayList<>();
    }

    public void insert(V value, int priority) {

        Node node = new Node(value, priority);

        heap.add(node);

        int i = heap.size() - 1;

        while (i > 0) {

            int parent = (i - 1) / 2;

            if (heap.get(parent).priority >= heap.get(i).priority)
                break;

            Node temp = heap.get(parent);
            heap.set(parent, heap.get(i));
            heap.set(i, temp);

            i = parent;
        }
    }

    public V deleteMax() {

        if (heap.isEmpty())
            throw new IllegalStateException("Priority queue is empty.");

        V max = heap.get(0).value;

        heap.set(0, heap.get(heap.size() - 1));
        heap.remove(heap.size() - 1);

        int i = 0;

        while (2 * i + 1 < heap.size()) {

            int left = 2 * i + 1;
            int right = 2 * i + 2;
            int largest = left;

            if (right < heap.size() && heap.get(right).priority > heap.get(left).priority)

                largest = right;

            if (heap.get(i).priority >= heap.get(largest).priority)
                break;

            Node temp = heap.get(i);
            heap.set(i, heap.get(largest));
            heap.set(largest, temp);

            i = largest;
        }

        return max;
    }

    public V getMax() {

        if (heap.isEmpty())
            throw new IllegalStateException("Priority queue is empty.");

        return heap.get(0).value;
    }

    public int getMaxPriority() {

        if (heap.isEmpty())
            throw new IllegalStateException("Priority queue is empty.");

        return heap.get(0).priority;
    }

    public int size() {
        return heap.size();
    }

    public boolean isEmpty() {
        return heap.isEmpty();
    }

    public void clear() {
        heap.clear();
    }
}