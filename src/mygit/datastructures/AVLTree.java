package mygit.datastructures;

public class AVLTree<V> {

    private class Node {

        String key;
        V value;

        Node left;
        Node right;

        int height;

        Node(String key, V value) {
            this.key = key;
            this.value = value;

            left = null;
            right = null;

            height = 1;
        }
    }

    private Node root;
    private int size;

    public AVLTree() {
        root = null;
        size = 0;
    }

    private int getHeight(Node node) {

        if (node == null) {
            return 0;
        }

        return node.height;
    }

    private void updateHeight(Node node) {

        int leftHeight = getHeight(node.left);
        int rightHeight = getHeight(node.right);

        if (leftHeight > rightHeight) {
            node.height = leftHeight + 1;
        } else {
            node.height = rightHeight + 1;
        }
    }

    private int getBalance(Node node) {

        if (node == null) {
            return 0;
        }

        return getHeight(node.left) - getHeight(node.right);

    }

    private Node rotateRight(Node node) {

        Node left = node.left;
        Node temp = left.right;

        left.right = node;
        node.left = temp;

        updateHeight(node);
        updateHeight(left);

        return left;
    }

    private Node rotateLeft(Node node) {

        Node right = node.right;
        Node temp = right.left;

        right.left = node;
        node.right = temp;

        updateHeight(node);
        updateHeight(right);

        return right;
    }

    private Node balance(Node node) {

        updateHeight(node);

        int balance = getBalance(node);

        if (balance > 1) {

            if (getBalance(node.left) < 0) {
                node.left = rotateLeft(node.left);
            }

            return rotateRight(node);
        }

        if (balance < -1) {

            if (getBalance(node.right) > 0) {
                node.right = rotateRight(node.right);
            }

            return rotateLeft(node);
        }

        return node;
    }

    public void insert(String key, V value) {

        checkKey(key);

        root = insert(root, key, value);
    }

    private Node insert(Node node, String key, V value) {

        if (node == null) {
            size++;
            return new Node(key, value);
        }

        int result = key.compareTo(node.key);

        if (result < 0) {

            node.left = insert(node.left, key, value);

        } else if (result > 0) {

            node.right = insert(node.right, key, value);

        } else {

            node.value = value;
            return node;
        }

        return balance(node);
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

    public void remove(String key) {

        checkKey(key);

        if (contains(key)) {

            root = remove(root, key);
            size--;
        }
    }

    private Node remove(Node node, String key) {

        if (node == null) {
            return null;
        }

        int result = key.compareTo(node.key);

        if (result < 0) {

            node.left = remove(node.left, key);

        } else if (result > 0) {

            node.right = remove(node.right, key);

        } else {

            if (node.left == null) {
                return node.right;
            }

            if (node.right == null) {
                return node.left;
            }

            Node min = findMin(node.right);

            node.key = min.key;
            node.value = min.value;

            node.right = remove(node.right, min.key);
        }

        return balance(node);
    }

    private Node findMin(Node node) {

        while (node.left != null) {
            node = node.left;
        }

        return node;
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

    public int height() {
        return getHeight(root);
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
            throw new IllegalArgumentException("Key cannot be null.");
        }
    }
}