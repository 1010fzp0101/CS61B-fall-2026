import edu.princeton.cs.algs4.StdAudio;
import edu.princeton.cs.algs4.StdDraw;

/** A 16x16 tone matrix, built from scratch on top of StdDraw and your
 *  GuitarString. See the spec for the full description. The design is up to
 *  you — the snippets below are the only StdDraw magic you need. */
public class ToneMatrix {
    public static final int ROWS = 16;
    public static final int COLS = 16;

    private boolean[][] grid;
    public GuitarString[] gsArr;
    public int[] frequence;

    /* ------------------------------------------------------------------
     * The two StdDraw primitives you need (given):
     *
     * 1. Drawing a filled rectangle. If you set the coordinate system with
     *
     *        StdDraw.setXscale(0, COLS);
     *        StdDraw.setYscale(0, ROWS);
     *
     *    then the cell in column c, row r (r = 0 at the BOTTOM) is a unit
     *    square you can draw with:
     *
     *        StdDraw.setPenColor(StdDraw.BOOK_LIGHT_BLUE);   // any color
     *        StdDraw.filledRectangle(c + 0.5, r + 0.5, 0.45, 0.45);
     *
     *    (The arguments are the CENTER x, center y, half-width, half-height.)
     *
     * 2. Registering clicks. Inside your main loop:
     *
     *        if (StdDraw.isMousePressed()) {
     *            int c = (int) StdDraw.mouseX();   // column clicked
     *            int r = (int) StdDraw.mouseY();   // row clicked
     *            ...
     *        }
     *
     *    Beware: isMousePressed() stays true for MANY loop iterations while
     *    the button is down. If you toggle a cell on every iteration it will
     *    flicker madly. You'll want to remember whether the mouse was already
     *    down on the previous iteration and only act on the transition.
     *    (Nice upgrade: also toggle when a held mouse crosses into a NEW
     *    cell - then you can paint patterns with one sweep.)
     *
     * Optional, for smoother animation: call StdDraw.enableDoubleBuffering()
     * once at startup, and StdDraw.show() after you finish redrawing a frame.
     * ------------------------------------------------------------------ */

    public ToneMatrix() {
        grid = new boolean[ROWS][COLS];
        for (boolean[] row : grid) {
            java.util.Arrays.fill(row, false);
        }
        gsArr = new GuitarString[ROWS];
        frequence = new int[]{0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24, 26, 28, 31, 33, 36};
        for (int i = 0; i < gsArr.length; ++i) {
            gsArr[i] = new GuitarString(130.81 * Math.pow(2, (float)frequence[i] / 12));
        }
    }

    public void setMatrix() {
        StdDraw.setXscale(0, ROWS);
        StdDraw.setYscale(0, COLS);
        StdDraw.setPenColor(StdDraw.TEAL);
        for (int r = 0; r < ROWS; ++r) {
            for (int c = 0; c < COLS; ++c) {
                StdDraw.filledRectangle(c + 0.5, r + 0.5, 0.45, 0.45);
            }
        }
    }

    public void toggleGridAt(int r, int c) {
        if (!grid[r][c]) {
            grid[r][c] = true;
            StdDraw.setPenColor(StdDraw.LIME);
            StdDraw.filledRectangle(c + 0.5, r + 0.5, 0.45, 0.45);
        } else {
            grid[r][c] = false;
            StdDraw.setPenColor(StdDraw.TEAL);
            StdDraw.filledRectangle(c + 0.5, r + 0.5, 0.45, 0.45);
        }
    }

    public void playSample(int c) {
        double sum = 0;
        for (int i = 0; i < ROWS; ++i) {
            sum += gsArr[i].sample();
            gsArr[i].tic();
        }
        StdAudio.play(sum);
    }

    public void play(int c) {
        for (int i = 0; i < ROWS; ++i) {
            if (grid[i][c]) {
                gsArr[i].pluck();
            }
        }
    }

    public void renderAtColumn(int c) {
        StdDraw.setPenColor(StdDraw.GRAY);
        for (int i = 0; i < ROWS; ++i) {
            if (!grid[i][c]) {
                StdDraw.filledRectangle(c + 0.5, i + 0.5, 0.45, 0.45);
            }
        }
    }

    public void cancelRenderAtColumn(int c) {
        StdDraw.setPenColor(StdDraw.TEAL);
        for (int i = 0; i < ROWS; ++i) {
            if (!grid[i][c]) {
                StdDraw.filledRectangle(c + 0.5, i + 0.5, 0.45, 0.45);
            }
        }
    }

    static void main() {
        // TODO: Build the tone matrix! You have complete design freedom.
        //       The behavior you're aiming for:
        //
        //   - A 16x16 grid of cells, each either on or off. Clicking a cell
        //     toggles it.
        //   - One GuitarString per ROW. Row r's frequency should be the rth
        //     note of a pentatonic scale (see the spec for the frequencies) —
        //     low notes at the bottom, high notes at the top.
        //   - A cursor sweeps across the columns, left to right, forever
        //     (wrapping around). When the cursor enters a column, every
        //     lit cell in that column plucks its row's string.
        //   - Meanwhile, on every iteration of your loop, play the sum of all
        //     strings' samples with StdAudio.play(...) and tic() every string
        //     — exactly like PentatonicKeyboard, just with 16 strings.
        //
        //       Timing hint: your loop plays 44100 samples per second, so
        //       counting samples IS your clock. Advancing the cursor once
        //       every ~6000 samples gives a pleasant tempo.
        //
        //       Drawing hint: redrawing the whole grid on every loop
        //       iteration will wreck your audio. Only redraw when something
        //       changed (a click happened or the cursor moved).
        ToneMatrix tm = new ToneMatrix();
        tm.setMatrix();
        int cursor = 0;
        int sampleCounts = 0;
        boolean mouseDown = false;
        boolean pressed = false;
        while (true) {
            if (sampleCounts % 6000 == 0) {
                tm.cancelRenderAtColumn((cursor + COLS - 1) % COLS);
                tm.renderAtColumn(cursor);
                tm.play(cursor);
                cursor = (cursor + 1) % 16;
            }
            pressed = StdDraw.isMousePressed();
            if (pressed && !mouseDown) {
                int c = (int) StdDraw.mouseX();
                int r = (int) StdDraw.mouseY();
                tm.toggleGridAt(r, c);
            }
            mouseDown = pressed;
            tm.playSample(cursor);
            sampleCounts += 1;
        }
    }
}
