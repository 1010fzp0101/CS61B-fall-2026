import jakarta.servlet.http.Part;

import java.util.ArrayList;
import java.util.List;

public class LinkedListDeque61B<T> implements Deque61B<T> {
    private class Node {
        public T item;
        public Node prev;
        public Node next;
        Node(T item, Node prev, Node next) {
            this.item = item;
            this.prev = prev;
            this.next = next;
        }
    }
    private int size;
    private Node sentinel;

    public LinkedListDeque61B() {
        size = 0;
        sentinel = new Node(null, null, null);
        sentinel.prev = sentinel;
        sentinel.next = sentinel;
    }

    @Override
    public void addFirst(T x) {
        Node adder = new Node(x, sentinel, sentinel.next);
        sentinel.next.prev = adder;
        sentinel.next = adder;
        size++;
    }

    @Override
    public void addLast(T x) {
        Node adder = new Node(x, sentinel.prev, sentinel);
        sentinel.prev.next = adder;
        sentinel.prev = adder;
        size++;
    }

    @Override
    public List<T> toList() {
        List<T>  returnList = new ArrayList<>();
        Node tmp = sentinel.next;
        while (tmp != sentinel) {
            returnList.add(tmp.item);
            tmp = tmp.next;
        }
        return returnList;
    }

    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public T getFirst() {
        if (size == 0) {
            return null;
        }
        return sentinel.next.item;
    }

    @Override
    public T getLast() {
        if (size == 0) {
            return null;
        }
        return sentinel.prev.item;
    }

    @Override
    public T removeFirst() {
        if (size == 0) {
            return null;
        }
        T val = sentinel.next.item;
        sentinel.next.next.prev = sentinel;
        sentinel.next = sentinel.next.next;
        size--;
        return val;
    }

    @Override
    public T removeLast() {
        if (size == 0) {
            return null;
        }
        T val = sentinel.prev.item;
        sentinel.prev.prev.next = sentinel;
        sentinel.prev = sentinel.prev.prev;
        size--;
        return val;
    }

    @Override
    public T get(int index) {
        if (index >= size || index < 0) {
            return null;
        }
        Node tmp = sentinel;
        for (int i = 0; i <= index; ++i) {
            tmp = tmp.next;
        }
        return tmp.item;
    }

    @Override
    public T getRecursive(int index) {
        if (index >= size || index < 0) {
            return null;
        }
        return getRecursiveHelper(index, sentinel.next);
    }

    private T getRecursiveHelper(int index, Node node) {
        if (index == 0) {
            return node.item;
        }
        return getRecursiveHelper(index - 1, node.next);
    }

    void main() {
        Deque61B<Integer> lld = new LinkedListDeque61B<>();
        lld.addFirst(1);
        lld.addFirst(2);
        lld.addLast(3);
    }
}
