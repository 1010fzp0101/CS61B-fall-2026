package hashmap;

import org.jspecify.annotations.NonNull;
import org.knowm.xchart.internal.chartpart.Axis_;

import java.util.*;

/**
 *  A hash table-backed Map implementation.
 *
 *  Assumes null keys will never be inserted, and does not resize down upon remove().
 *  @author YOUR NAME HERE
 */
public class MyHashMap<K, V> implements Map61B<K, V> {

    /**
     * Protected helper class to store key/value pairs
     * The protected qualifier allows subclass access
     */
    protected class Node {
        K key;
        V value;

        Node(K k, V v) {
            key = k;
            value = v;
        }
    }

    /* Instance Variables */
    private Collection<Node>[] buckets;
    // You should probably define some more!
    int capacity;
    double loadFactor;
    int size;

    /** Constructors */
    public MyHashMap() {
        this(16, 0.75);
    }

    public MyHashMap(int initialCapacity) {
        this(initialCapacity, 0.75);
    }

    /**
     * MyHashMap constructor that creates a backing array of initialCapacity.
     * The load factor (# items / # buckets) should always be <= loadFactor
     *
     * @param initialCapacity initial size of backing array
     * @param loadFactor maximum load factor
     */
    public MyHashMap(int initialCapacity, double loadFactor) {
        capacity = initialCapacity;
        this.loadFactor = loadFactor;
        buckets = new Collection[initialCapacity];
        for (int i = 0; i < initialCapacity; ++i) {
            buckets[i] = createBucket();
        }
        size = 0;
    }

    /**
     * Returns a data structure to be a hash table bucket
     *
     * The only requirements of a hash table bucket are that we can:
     *  1. Insert items (`add` method)
     *  2. Remove items (`remove` method)
     *  3. Iterate through items (`iterator` method)
     *  Note that this is referring to the hash table bucket itself,
     *  not the hash map itself.
     *
     * Each of these methods is supported by java.util.Collection,
     * Most data structures in Java inherit from Collection, so we
     * can use almost any data structure as our buckets.
     *
     * Override this method to use different data structures as
     * the underlying bucket type
     *
     * BE SURE TO CALL THIS FACTORY METHOD INSTEAD OF CREATING YOUR
     * OWN BUCKET DATA STRUCTURES WITH THE NEW OPERATOR!
     */
    protected Collection<Node> createBucket() {
        return new LinkedList<>();
    }

    private void resize() {
        Collection<Node>[] that = new Collection[capacity * 2];
        for (int i = 0; i < capacity * 2; ++i) {
            that[i] = createBucket();
        }
        for (int i = 0; i < capacity; ++i) {
            for (Node node : buckets[i]) {
                int index = Math.floorMod(node.key.hashCode(), capacity * 2);
                that[index].add(node);
            }
        }
        capacity *= 2;
        buckets = that;
    }

    @Override
    public void put(K key, V value) {
        if ((double)size / capacity > loadFactor) {
            resize();
        }
        int index = Math.floorMod(key.hashCode(), capacity);
        for (Node node : buckets[index]) {
            if (node.key.equals(key)) {
                node.value = value;
                return;
            }
        }
        buckets[index].add(new Node(key, value));
        size += 1;
    }

    @Override
    public V get(K key) {
        int index = Math.floorMod(key.hashCode(), capacity);
        for (Node node : buckets[index]) {
            if (node.key.equals(key)) {
                return node.value;
            }
        }
        return null;
    }

    @Override
    public boolean containsKey(K key) {
        int index = Math.floorMod(key.hashCode(), capacity);
        for (Node node : buckets[index]) {
            if (node.key.equals(key)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void clear() {
        size = 0;
        for (int i = 0; i < capacity; ++i) {
            buckets[i] = createBucket();
        }
    }

    @Override
    public Set<K> keySet() {
        Set<K> set = new HashSet<>();
        for (Collection<Node> c : buckets) {
            for (Node node : c) {
                set.add(node.key);
            }
        }
        return set;
    }

    @Override
    public V remove(K key) {
        int index = Math.floorMod(key.hashCode(), capacity);
        for (Node node : buckets[index]) {
            if (node.key == key) {
                buckets[index].remove(node);
                size -= 1;
                return node.value;
            }
        }
        return null;
    }

    @Override
    public @NonNull Iterator<K> iterator() {
        return new myIterator();
    }

    private class myIterator implements Iterator<K> {
        int index;
        Iterator<Node> iter;

        public myIterator() {
            iter = null;
            index = 0;
        }

        @Override
        public boolean hasNext() {
            if (iter != null) {
                if (iter.hasNext()) {
                    return true;
                }
                index++;
            }
            while (index != capacity - 1) {
                iter = buckets[index].iterator();
                if (iter.hasNext()) {
                    return true;
                }
                index++;
            }
            return false;
        }

        @Override
        public K next() {
            return iter.next().key;
        }
    }

}
