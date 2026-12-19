public class PercolationNotUseWQU {
    private enum state {
        BLOCKED,
        OPEN_EMPTY,
        OPEN_FULL,
    }
    private state[][] grid;

    public PercolationNotUseWQU(int N) {
        grid = new state[N][N];
        for (int i = 0; i < N; ++i) {
            java.util.Arrays.fill(grid[i], state.BLOCKED);
        }
    }

    public void open(int row, int col) {
        if (grid.length == 1) {
            grid[row][col] = state.OPEN_FULL;
            return;
        }
        grid[row][col] = state.OPEN_EMPTY;
        if (row == 0) {
            grid[row][col] = state.OPEN_FULL;
            if (grid[row + 1][col] == state.OPEN_EMPTY) {
                grid[row + 1][col] = state.OPEN_FULL;
                spread(row + 1, col);
            }
            return;
        }
        if (grid[row - 1][col] == state.OPEN_FULL) {
            grid[row][col] = state.OPEN_FULL;
            spread(row, col);
            return;
        }
        if (col > 0 && grid[row][col - 1] == state.OPEN_FULL) {
            grid[row][col] = state.OPEN_FULL;
            spread(row, col);
            return;
        }
        if (col < grid.length - 1 && grid[row][col + 1] == state.OPEN_FULL) {
            grid[row][col] = state.OPEN_FULL;
            spread(row, col);
        }
    }

    private void spread(int row, int col) {
        if (row < grid.length - 1) {
            if (grid[row + 1][col] == state.OPEN_EMPTY) {
                grid[row + 1][col] = state.OPEN_FULL;
                spread(row + 1, col);
            }
        }
        if (row > 0) {
            if (grid[row - 1][col] == state.OPEN_EMPTY) {
                grid[row - 1][col] = state.OPEN_FULL;
                spread(row - 1, col);
            }
        }
        if (col > 0) {
            if (grid[row][col - 1] == state.OPEN_EMPTY) {
                grid[row][col - 1] = state.OPEN_FULL;
                spread(row, col - 1);
            }
        }
        if (col < grid.length - 1) {
            if (grid[row][col + 1] == state.OPEN_EMPTY) {
                grid[row][col + 1] = state.OPEN_FULL;
                spread(row, col + 1);
            }
        }
    }

    public boolean isOpen(int row, int col) {
        return grid[row][col] != state.BLOCKED;
    }

    public boolean isFull(int row, int col) {
        return grid[row][col] == state.OPEN_FULL;
    }

    public int numberOfOpenSites() {
        int size = 0;
        for (state[] states : grid) {
            for (int k = 0; k < grid.length; ++k) {
                if (states[k] != state.BLOCKED) {
                    size++;
                }
            }
        }
        return size;
    }

    public boolean percolates() {
        for (int i = 0; i < grid.length; ++i) {
            if (grid[grid.length - 1][i] == state.OPEN_FULL) {
                return true;
            }
        }
        return false;
    }

}
