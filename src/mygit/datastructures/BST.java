package mygit.datastructures;

public class BST<V> {

    private class Node {

        String key;
        V value;
        Node left;
        Node right;

        Node(String key, V value) {
            this.key = key;
            this.value = value;
            left = null;
            right = null;
        }
    }

    private Node root;
    private int size;

    public BST() {
        root = null;
        size = 0;
    }

    public void insert(String key, V value) {

        checkKey(key);

        Node newNode = new Node(key, value);

        if (root == null) {
            root = newNode;
            size++;
            return;
        }

        Node node = root;

        while (true) {

            int result = key.compareTo(node.key);

            if (result == 0) {
                return;
            }

            if (result < 0) {

                if (node.left == null) {
                    node.left = newNode;
                    size++;
                    return;
                }

                node = node.left;

            } else {

                if (node.right == null) {
                    node.right = newNode;
                    size++;
                    return;
                }

                node = node.right;
            }
        }
    }

    public V search(String key) {

        Node node = findNode(key);

        if (node == null) {
            return null;
        }

        return node.value;
    }

    public boolean contains(String key) {
        return findNode(key) != null;
    }

    private Node findNode(String key) {

        checkKey(key);

        Node node = root;

        while (node != null) {

            int result = key.compareTo(node.key);

            if (result == 0) {
                return node;
            }

            if (result < 0) {
                node = node.left;
            } else {
                node = node.right;
            }
        }

        return null;
    }

    public MyArrayList<V> inOrder() {

        MyArrayList<V> list = new MyArrayList<>();

        inOrder(root, list);

        return list;
    }

    private void inOrder(Node node, MyArrayList<V> list) {

        if (node == null) {
            return;
        }

        inOrder(node.left, list);

        list.add(node.value);

        inOrder(node.right, list);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        root = null;
        size = 0;
    }

    private void checkKey(String key) {

        if (key == null) {
            throw new IllegalArgumentException("Key cannot be null." );
        }
    }
}