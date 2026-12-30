package mygit.datastructures;

public class MyLinkedList<T> {

    private class Node {

        T data;
        Node next;
        Node prev;

        Node(T data) {
            this.data = data;
            next = null;
            prev = null;
        }
    }

    private Node head;
    private Node tail;
    private int size;

    public MyLinkedList() {
        head = null;
        tail = null;
        size = 0;
    }

    public void addFirst(T data) {

        Node node = new Node(data);

        if (head == null) {
            head = node;
            tail = node;
        } else {
            node.next = head;
            head.prev = node;
            head = node;
        }

        size++;
    }

    public void addLast(T data) {

        Node node = new Node(data);

        if (tail == null) {
            head = node;
            tail = node;
        } else {
            node.prev = tail;
            tail.next = node;
            tail = node;
        }

        size++;
    }

    public T getFirst() {
        checkEmpty();
        return head.data;
    }

    public T getLast() {
        checkEmpty();
        return tail.data;
    }

    public T removeFirst() {

        checkEmpty();

        T data = head.data;

        if (head == tail) {
            head = null;
            tail = null;
        } else {
            head = head.next;
            head.prev = null;
        }

        size--;

        return data;
    }

    public T removeLast() {

        checkEmpty();

        T data = tail.data;

        if (head == tail) {
            head = null;
            tail = null;
        } else {
            tail = tail.prev;
            tail.next = null;
        }

        size--;

        return data;
    }

    public T get(int index) {

        checkIndex(index);

        Node node = head;

        for (int i = 0; i < index; i++) {
            node = node.next;
        }

        return node.data;
    }

    // از انتها به ابتدا
    public MyArrayList<T> reversed() {

        MyArrayList<T> list = new MyArrayList<>();

        Node node = tail;

        while (node != null) {
            list.add(node.data);
            node = node.prev;
        }

        return list;
    }

    public boolean contains(T data) {

        Node node = head;

        while (node != null) {

            if (data == null) {
                if (node.data == null) {
                    return true;
                }
            } else {
                if (data.equals(node.data)) {
                    return true;
                }
            }

            node = node.next;
        }

        return false;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        head = null;
        tail = null;
        size = 0;
    }

    private void checkEmpty() {

        if (isEmpty()) {
            throw new IllegalStateException("List is empty.");
        }
    }

    private void checkIndex(int index) {

        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Invalid index: " + index );
        }
    }
}