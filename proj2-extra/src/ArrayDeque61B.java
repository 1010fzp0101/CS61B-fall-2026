import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ArrayDeque61B<T> implements Deque61B<T> {
    private T[] items;
    private int head;
    private int tail;
    private int size;
    private int capacity;

    public ArrayDeque61B() {
        capacity = 8;
        items = (T[]) new Object[capacity];
        head = -1;
        tail = -1;
        size = 0;
    }

    /**
     * Add {@code x} to the front of the deque. Assumes {@code x} is never null.
     *
     * @param x item to add
     */
    @Override
    public void addFirst(T x) {
        if (size == capacity) {
            expansion();
        }
        if (size == 0) {
            head = 4;
            tail = 4;
        } else {
            head = backward(head, capacity);
        }
        items[head] = x;
        size += 1;
    }

    /**
     * Add {@code x} to the back of the deque. Assumes {@code x} is never null.
     *
     * @param x item to add
     */
    @Override
    public void addLast(T x) {
        if (size == capacity) {
            expansion();
        }
        if (size == 0) {
            head = 4;
            tail = 4;
        } else {
            tail = forward(tail, capacity);
        }
        items[tail] = x;
        size += 1;
    }

    /**
     * Returns a List copy of the deque. Does not alter the deque.
     *
     * @return a new list copy of the deque.
     */
    @Override
    public List<T> toList() {
        List<T> returnList = new ArrayList<>();
        for (int i = head, k = 0; k < size; i = forward(i, capacity), k++) {
            returnList.add(items[i]);
        }
        return returnList;
    }

    /**
     * Returns if the deque is empty. Does not alter the deque.
     *
     * @return {@code true} if the deque has no elements, {@code false} otherwise.
     */
    @Override
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Returns the size of the deque. Does not alter the deque.
     *
     * @return the number of items in the deque.
     */
    @Override
    public int size() {
        return size;
    }

    /**
     * Return the element at the front of the deque, if it exists.
     *
     * @return element, otherwise {@code null}.
     */
    @Override
    public T getFirst() {
        if (size == 0) {
            return null;
        }
        return items[head];
    }

    /**
     * Return the element at the back of the deque, if it exists.
     *
     * @return element, otherwise {@code null}.
     */
    @Override
    public T getLast() {
        if (size == 0) {
            return null;
        }
        return items[tail];
    }

    /**
     * Remove and return the element at the front of the deque, if it exists.
     *
     * @return removed element, otherwise {@code null}.
     */
    @Override
    public T removeFirst() {
        if (size == 0) {
            return null;
        }
        T tmp = items[head];
        items[head] = null;
        head = forward(head, capacity);
        size--;
        if (capacity >= 16 && size * 4 <= capacity) {
            shrink();
        }
        return tmp;
    }

    /**
     * Remove and return the element at the back of the deque, if it exists.
     *
     * @return removed element, otherwise {@code null}.
     */
    @Override
    public T removeLast() {
        if (size == 0) {
            return null;
        }
        T tmp = items[tail];
        items[tail] = null;
        tail = backward(tail, capacity);
        size--;
        if (capacity >= 16 && size * 4 <= capacity) {
            shrink();
        }
        return tmp;
    }

    /**
     * The Deque61B abstract data type does not typically have a get method,
     * but we've included this extra operation to provide you with some
     * extra programming practice. Gets the element, iteratively. Returns
     * null if index is out of bounds. Does not alter the deque.
     *
     * @param index index to get
     * @return element at {@code index} in the deque
     */
    @Override
    public T get(int index) {
        if (index >= size || index < 0) {
            return null;
        }
        return items[forward(head + index - 1, capacity)];
    }

    /**
     * This method technically shouldn't be in the interface, but it's here
     * to make testing nice. Gets an element, recursively. Returns null if
     * index is out of bounds. Does not alter the deque.
     *
     * @param index index to get
     * @return element at {@code index} in the deque
     */
    @Override
    public T getRecursive(int index) {
        throw new UnsupportedOperationException("No need to implement getRecursive for ArrayDeque61B.");
    }

    private int forward(int i, int capacity) {
        return (i + 1) % capacity;
    }

    private int backward(int i, int capacity) {
        return (i - 1 + capacity) % capacity;
    }



    private void expansion() {
        T[] newItems = (T[]) new Object[capacity * 2];
        int i, k, u;
        for (i = capacity, k = 0, u = head; k != size; i = forward(i, capacity * 2), u = forward(u, capacity), k++) {
            newItems[i] = items[u];
        }
        head = capacity;
        tail = backward(i, capacity * 2);
        items = newItems;
        capacity *= 2;
    }

    private void shrink() {
        T[] newItems = (T[]) new Object[capacity / 2];
        int i, k, u;
        for (i = capacity / 4, k = 0, u = head; k != size; i = forward(i, capacity / 2), u = forward(u, capacity), k++) {
            newItems[i] = items[u];
        }
        head = capacity / 4;
        tail = backward(i, capacity / 2);
        items = newItems;
        capacity /= 2;
    }

    private class ArrayDeque61BIterator implements Iterator<T> {
        int pos;
        int s;

        public ArrayDeque61BIterator() {
            pos = head;
            s = 0;
        }

        public boolean hasNext() {
            return s != size;
        }

        public T next() {
            T tmp = items[pos];
            pos = forward(pos, capacity);
            s++;
            return tmp;
        }
    }

    public Iterator<T> iterator() {
        return new ArrayDeque61BIterator();
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof ArrayDeque61B ob) {
            if (size() != ob.size())  {
                return false;
            }
            for (int i = 0; i < size(); ++i) {
                if (!get(i).equals(ob.get(i))) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder("[");
        for (T item : this) {
            s.append(item);
            s.append(", ");
        }
        if (s.length() != 1) {
            s.delete(s.length() - 2, s.length());
        }
        s.append("]");
        return s.toString();
    }

    void main() {
        Deque61B<Integer> d = new ArrayDeque61B<>();
        for (int i = 0; i < 5; ++i) {
            d.addLast(i);
        }
        for (int i = 0; i < 5; ++i) {
            d.addFirst(i);
        }
        for (int i = 0; i < 7; ++i) {
            d.removeLast();
        }
        for (int i = 20; i < 30; ++i) {
            d.addLast(i);
        }
        for (int i = 30; i < 40; ++i) {
            d.addFirst(i);
        }
        for (int item : d) {
            IO.println(item);
        }
    }

    /* this method is  for test */
    public int getHeadPos() {
        return head;
    }

    /* This method is for test */
    public int getTailPos() {
        return tail;
    }

    /* This method is for test */
    public T getItemAtPos(int i) {
        return items[i];
    }

    /* This method is for test */
    public int getCapacity() {
        return capacity;
    }
}
