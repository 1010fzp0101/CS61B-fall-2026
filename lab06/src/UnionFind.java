public class UnionFind {
    int[] arr;
    int size;

    /* Creates a UnionFind data structure holding N items. Initially, all
       items are in disjoint sets. */
    public UnionFind(int N) {
        arr = new int[N];
        java.util.Arrays.fill(arr, -1);
        size = N;
    }

    /* Returns the size of the set V belongs to. */
    public int sizeOf(int v) {
        if (v >= size || v < 0) {
            throw new IllegalArgumentException("Some comment to describe the reason for throwing.");
        }
        while (v >= 0) {
            v = arr[v];
        }
        return -v;
    }

    /* Returns the parent of V. If V is the root of a tree, returns the
       negative size of the tree for which V is the root. */
    public int parent(int v) {
        if (v >= size || v < 0) {
            throw new IllegalArgumentException("Some comment to describe the reason for throwing.");
        }
        return arr[v];
    }

    /* Returns true if nodes/vertices V1 and V2 are connected. */
    public boolean connected(int v1, int v2) {
        if (v1 >= size || v1 < 0 || v2 >= size || v2 < 0) {
            throw new IllegalArgumentException("Some comment to describe the reason for throwing.");
        }
        while (arr[v1] >= 0) {
            v1 = arr[v1];
        }
        while (arr[v2] >= 0) {
            v2 = arr[v2];
        }
        return v1 == v2;
    }

    /* Returns the root of the set V belongs to. Path-compression is employed
       allowing for fast search-time. If invalid items are passed into this
       function, throw an IllegalArgumentException. */
    public int find(int v) {
        if (v >= size || v < 0) {
            throw new IllegalArgumentException("Some comment to describe the reason for throwing.");
        }
        if (arr[v] < 0) {
            return v;
        }
        if (arr[arr[v]] < 0) {
            return arr[v];
        }
        arr[v] = find(arr[v]);
        return arr[v];
    }

    /* Connects two items V1 and V2 together by connecting their respective
       sets. V1 and V2 can be any element, and a union-by-size heuristic is
       used. If the sizes of the sets are equal, tie break by connecting V1's
       root to V2's root. Union-ing an item with itself or items that are
       already connected should not change the structure. */
    public void union(int v1, int v2) {
        if (v1 >= size || v1 < 0 || v2 >= size || v2 < 0) {
            throw new IllegalArgumentException("Some comment to describe the reason for throwing.");
        }
        v1 = find(v1);
        v2 = find(v2);
        if (v1 == v2) {
            return;
        }
        if (arr[v1] < arr[v2]) {
            arr[v1] += arr[v2];
            arr[v2] = v1;
        } else {
            arr[v2] += arr[v1];
            arr[v1] = v2;
        }
    }

}
