import edu.princeton.cs.algs4.WeightedQuickUnionUF;

public class Percolation {
    private WeightedQuickUnionUF grid;
    private WeightedQuickUnionUF backWash;
    int N;
    int numBlocked;

    public Percolation(int N) {
        if (N <= 0) {
            throw new java.lang.IllegalArgumentException();
        }
        grid = new WeightedQuickUnionUF(2 * N * N + 1);
        backWash = new WeightedQuickUnionUF(2 * N * N + 2);
        this.N = N;
        numBlocked = N * N;
    }

    public void open(int row, int col) {
        if (row < 0 || col < 0 || row >= N || col >= N) {
            throw new java.lang.IndexOutOfBoundsException();
        }
        if (isOpen(row, col)) {
            return;
        }
        if (row == N - 1) {
            backWash.union(N * row + col, N * N + N * row + col);
            backWash.union(N * row + col, N * N * 2 + 1);
        }
        grid.union(N * row + col, N * N + N * row + col);
        if (row == 0) {
            grid.union(col, 2 * N * N);
            backWash.union(col, 2 * N * N);
        } else if (isOpen(row - 1, col)) {
            grid.union(N * (row - 1) + col, N * row + col);
            backWash.union(N * (row - 1) + col, N * row + col);
        }
        if (row < N - 1 && isOpen(row + 1, col)) {
            grid.union(N * (row + 1) + col, N * row + col);
            backWash.union(N * (row + 1) + col, N * row + col);
        }
        if (col > 0 && isOpen(row, col - 1)) {
            grid.union(N * row + col - 1, N * row + col);
            backWash.union(N * row + col - 1, N * row + col);
        }
        if (col < N - 1 && isOpen(row, col + 1)) {
            grid.union(N * row + col + 1, N * row + col);
            backWash.union(N * row + col + 1, N * row + col);
        }
        numBlocked -= 1;
    }

    public boolean isOpen(int row, int col) {
        if (row < 0 || col < 0 || row >= N || col >= N) {
            throw new java.lang.IndexOutOfBoundsException();
        }
        return grid.find(N * row + col) == grid.find(N * N + N * row + col);
    }

    public boolean isFull(int row, int col) {
        if (row < 0 || col < 0 || row >= N || col >= N) {
            throw new java.lang.IndexOutOfBoundsException();
        }
        return grid.find(row * N + col) == grid.find(2 * N * N);
    }

    public int numberOfOpenSites() {
        return N * N - numBlocked;
    }

    public boolean percolates() {
        return backWash.find(2 * N * N) == backWash.find(2 * N * N + 1);
    }

}
