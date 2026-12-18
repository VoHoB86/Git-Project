package mygit.datastructures;

public class MyHashMap<V> {

    private static class Node<V> {

        String key;
        V value;
        Node<V> next;

        Node(String key, V value) {
            this.key = key;
            this.value = value;
            next = null;
        }
    }

    private Node<V>[] table;
    private int size;
    private int capacity;

    private static final double LOAD_FACTOR = 0.75;

    public MyHashMap() {
        this(16);
    }

    @SuppressWarnings("unchecked")
    public MyHashMap(int capacity) {

        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive.");
        }

        this.capacity = capacity;
        table = new Node[capacity];
        size = 0;
    }

    private int hash(String key) {

        int hash = 0;

        for (int i = 0; i < key.length(); i++) {
            hash = hash * 31 + key.charAt(i);
        }

        return hash;
    }

    private int getIndex(String key) {

        if (key == null) {
            throw new IllegalArgumentException("Key cannot be null.");
        }

        int index = hash(key) % capacity;

        if (index < 0) {
            index = index + capacity;
        }

        return index;
    }

    public void put(String key, V value) {

        int index = getIndex(key);

        Node<V> node = table[index];
        Node<V> prev = null;

        while (node != null) {

            if (node.key.equals(key)) {
                node.value = value;
                return;
            }

            prev = node;
            node = node.next;
        }

        Node<V> newNode = new Node<>(key, value);

        if (prev == null) {
            table[index] = newNode;
        } else {
            prev.next = newNode;
        }

        size++;

        if (size > capacity * LOAD_FACTOR) {
            resize();
        }
    }

    public V get(String key) {

        int index = getIndex(key);

        Node<V> node = table[index];

        while (node != null) {

            if (node.key.equals(key)) {
                return node.value;
            }

            node = node.next;
        }

        return null;
    }

    public boolean containsKey(String key) {

        int index = getIndex(key);

        Node<V> node = table[index];

        while (node != null) {

            if (node.key.equals(key)) {
                return true;
            }

            node = node.next;
        }

        return false;
    }

    public V remove(String key) {

        int index = getIndex(key);

        Node<V> node = table[index];
        Node<V> prev = null;

        while (node != null) {

            if (node.key.equals(key)) {

                if (prev == null) {
                    table[index] = node.next;
                } else {
                    prev.next = node.next;
                }

                size--;

                return node.value;
            }

            prev = node;
            node = node.next;
        }

        return null;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {

        for (int i = 0; i < capacity; i++) {
            table[i] = null;
        }

        size = 0;
    }

    @SuppressWarnings("unchecked")
    private void resize() {

        Node<V>[] oldTable = table;

        capacity = capacity * 2;

        table = new Node[capacity];

        Node<V>[] tails = new Node[capacity];

        for (int i = 0; i < oldTable.length; i++) {

            Node<V> node = oldTable[i];

            while (node != null) {

                Node<V> next = node.next;

                int index = getIndex(node.key);

                node.next = null;

                if (table[index] == null) {
                    table[index] = node;
                    tails[index] = node;
                } else {
                    tails[index].next = node;
                    tails[index] = node;
                }

                node = next;
            }
        }
    }
}