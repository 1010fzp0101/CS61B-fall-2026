import org.jspecify.annotations.NonNull;

import java.util.*;

public class BSTMap<K extends Comparable<K>, V> implements Map61B<K, V>, Iterable<K> {

    private class Tree {
        K key;
        V value;
        Tree left;
        Tree right;
        public Tree(K key, V value, Tree left, Tree right) {
            this.key = key;
            this.value = value;
            this.left = left;
            this.right = right;
        }
    }

    Tree rootFather;
    Tree root;
    int size;

    public BSTMap() {
        root = null;
        rootFather = new Tree(null, null, null, root);
        size = 0;
    }

    /**
     * Associates the specified value with the specified key in this map.
     * If the map already contains the specified key, replaces the key's mapping
     * with the value specified.
     *
     * @param key
     * @param value
     */
    @Override
    public void put(K key, V value) {
        root = putHelper(key, value, root);
        rootFather.right = root;
    }

    private Tree putHelper(K key, V value, Tree root) {
        if (root == null) {
            size += 1;
            return new Tree(key, value, null, null);
        }
        if (key.compareTo(root.key) == 0) {
            root.value = value;
        } else if (key.compareTo(root.key) < 0) {
            root.left = putHelper(key, value, root.left);
        } else {
            root.right = putHelper(key, value, root.right);
        }
        return root;
    }

    /**
     * Returns the value to which the specified key is mapped, or null if this
     * map contains no mapping for the key.
     *
     * @param key
     */
    @Override
    public V get(K key) {
        return getHelper(key, root);
    }

    private V getHelper(K key, Tree root) {
        if (root == null) {
            return null;
        }
        if (key.compareTo(root.key) == 0) {
            return root.value;
        }
        if (key.compareTo(root.key) < 0) {
            return getHelper(key, root.left);
        }
        return getHelper(key, root.right);
    }

    /**
     * Returns whether this map contains a mapping for the specified key.
     *
     * @param key
     */
    @Override
    public boolean containsKey(K key) {
        return containsKeyHelper(key, root);
    }

    private boolean containsKeyHelper(K key, Tree root) {
        if (root == null) {
            return false;
        }
        if (key.compareTo(root.key) == 0) {
            return true;
        }
        if (key.compareTo(root.key) < 0) {
            return containsKeyHelper(key, root.left);
        }
        return containsKeyHelper(key, root.right);
    }

    /**
     * Returns the number of key-value mappings in this map.
     */
    @Override
    public int size() {
        return size;
    }

    /**
     * Removes every mapping from this map.
     */
    @Override
    public void clear() {
        root = null;
        size = 0;
    }

    /**
     * Returns a Set view of the keys contained in this map. Not required for Lab 7.
     * If you don't implement this, throw an UnsupportedOperationException.
     */
    @Override
    public Set<K> keySet() {
        Set<K> set = new TreeSet<>();
        keySetHelper(set, root);
        return set;
    }

    private void keySetHelper(Set<K> set, Tree t) {
        if (t == null) {
            return;
        }
        keySetHelper(set, t.left);
        set.add(t.key);
        keySetHelper(set, t.right);
    }

    /**
     * Removes the mapping for the specified key from this map if present,
     * or null if there is no such mapping.
     * Not required for Lab 7. If you don't implement this, throw an
     * UnsupportedOperationException.
     *
     * @param key
     */
    @Override
    public V remove(K key) {
        return deleteHelper(key, root, rootFather, 1);
    }

    /* direction means left or right, 0 means left, 1 meas right */
    private V deleteHelper(K key, Tree child, Tree father, int direction) {
        if (child == null) {
            return null;
        }
        if (child.key.compareTo(key) == 0) {
            V retVal = child.value;
            size -= 1;
            if (child.left == null && child.right == null) {
                if (child == root) {
                    root = null;
                }
                if (direction == 1) {
                    father.right = null;
                } else {
                    father.left = null;
                }
                return retVal;
            }
            if (child.left == null) {
                deleteRightMin(child);
            } else {
                deleteLeftMax(child);
            }
            return retVal;
        }
        if (key.compareTo(child.key) < 0) {
            return deleteHelper(key, child.left, child, 0);
        }
        return deleteHelper(key, child.right, child, 1);
    }

    private void deleteLeftMax(Tree t) {
        if (t.left.right == null) {
            t.key = t.left.key;
            t.value = t.left.value;
            t.left = t.left.left;
        } else {
            Tree tmp = t.left;
            while (tmp.right.right != null) {
                tmp = tmp.right;
            }
            t.key = tmp.right.key;
            t.value = tmp.right.value;
            tmp.right = tmp.right.left;
        }
    }

    private void deleteRightMin(Tree root) {
        if (root.right.left == null) {
            root.key = root.right.key;
            root.value = root.right.value;
            root.right = root.right.right;
        } else {
            Tree tmp = root.right;
            while (tmp.left.left != null) {
                tmp = tmp.left;
            }
            root.key = tmp.left.key;
            root.value = tmp.left.value;
            tmp.left = tmp.left.right;
        }
    }

    /**
     * Returns an iterator over elements of type {@code T}.
     *
     * @return an Iterator.
     */
    @Override
    public @NonNull Iterator<K> iterator() {
        return new BSTMapIterator();
    }

    private class BSTMapIterator implements Iterator<K> {
        List<K> list;

        public BSTMapIterator() {
            list = new ArrayList<>(size);
            initialHelper(root);
        }

        public void initialHelper(Tree t) {
            if (t == null) {
                return;
            }
            initialHelper(t.left);
            list.add(t.key);
            initialHelper(t.right);
        }

        @Override
        public boolean hasNext() {
            return !list.isEmpty();
        }

        @Override
        public K next() {
            if (root == null) {
                throw new NoSuchElementException();
            }
            if (!hasNext()) {
                return null;
            }
            K item = list.getFirst();
            list.removeFirst();
            return item;
        }
    }
}
