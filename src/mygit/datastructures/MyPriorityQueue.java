package mygit.datastructures;

public class MyPriorityQueue<V> {

    private class Node {

        V value;
        int priority;
        long time;

        Node(V value, int priority, long time) {
            this.value = value;
            this.priority = priority;
            this.time = time;
        }
    }

    private MyArrayList<Node> heap;

    public MyPriorityQueue() {
        heap = new MyArrayList<>();
    }


    private boolean isHigher(Node first, Node second) {

        if (first.priority != second.priority) {
            return first.priority > second.priority;
        }

        return first.time > second.time;
    }

    public void insert(V value, int priority) {

        insert(value, priority, 0);
    }

    public void insert(V value, int priority, long time) {

        Node node = new Node(value, priority, time);

        heap.add(node);

        int i = heap.size() - 1;

        while (i > 0) {

            int parent = (i - 1) / 2;

            if (!isHigher(heap.get(i), heap.get(parent)))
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

            if (right < heap.size() && isHigher(heap.get(right), heap.get(left)))
                largest = right;

            if (!isHigher(heap.get(largest), heap.get(i)))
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