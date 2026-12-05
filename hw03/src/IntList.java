public class IntList {
    int first;
    IntList rest;

    public IntList(int f, IntList r) {
        first = f;
        rest = r;
    }

    /** Return the size of the list using... recursion! */
    public int size() {
        if (rest == null) {
            return 1;
        }
        return 1 + this.rest.size();
    }

    /** Return the size of the list using no recursion! */
    public int iterativeSize() {
        IntList p = this;
        int totalSize = 0;
        while (p != null) {
            totalSize += 1;
            p = p.rest;
        }
        return totalSize;
    }

    /** Returns the ith item of this IntList. */
    public int get(int i) {
        if (i == 0) {
            return first;
        }
        return rest.get(i - 1);
    }

    /**
     * Returns an IntList identical to L, but with
     * each element incremented by x. Modifies the original list.
     * You are not allowed to use "new" in this method.
     */
    public static IntList incrRecursiveDestructive(IntList L, int x) {
        // TODO: Fill in this code
        incrRecursiveDestructiveHelper(L, x);
        return L;
    }

    private static void incrRecursiveDestructiveHelper(IntList M, int x) {
        if (M == null) {
            return;
        }
        M.first += x;
        incrRecursiveDestructiveHelper(M.rest, x);
    }

    /*
     * =================================================================
     * OPTIONAL METHODS
     * =================================================================
     */

    /**
     * Returns the sum of all elements in the IntList.
     */
    public int sum() {
        // Optional: Fill in this code
        return sumHelper(this, 0);
    }

    private int sumHelper(IntList L, int total) {
        if (L == null) {
            return total;
        }
        return sumHelper(L.rest, total + L.first);
    }

    /**
     * Destructively adds x to the end of the list.
     */
    public void addLast(int x) {
        addLastHelper(this, x);
    }

    private void addLastHelper(IntList L, int x) {
        if (L.rest == null) {
            L.rest = new IntList(x, null);
            return;
        }
        addLastHelper(L.rest, x);
    }

    /**
     * Destructively adds x to the front of this IntList.
     * This is a bit tricky to implement. The standard way to do this would be
     * to return a new IntList, but for practice, this implementation should
     * be destructive.
     */
    public void addFirst(int x) {
        this.rest = new IntList(this.first, this.rest);
        this.first = x;
    }
}
