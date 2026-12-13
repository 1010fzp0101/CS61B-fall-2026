/** A vibrating guitar string, simulated with the Karplus-Strong algorithm.
 *  The string's state lives in a Deque61B<Double> — this is where your
 *  ArrayDeque61B from Project 2 gets to make some noise.
 *
 *  Adapted from the Fall 2022 version of this assignment.
 */
public class GuitarString {
    /** Constants. Do not change. */
    private static final int SR = 44100;      // Sampling Rate
    private static final double DECAY = .996; // energy decay factor

    /* Buffer for storing sound data. */
    Deque61B<Double> buffer;

    /** Creates a guitar string of the given frequency. */
    public GuitarString(double frequency) {
        buffer = new ArrayDeque61B<>();
        for (int i = 0; i < Math.round(SR / frequency); ++i) {
            buffer.addLast(0.0);
        }
    }

    /** Plucks the guitar string by replacing the buffer with white noise. */
    public void pluck() {
        int size = buffer.size();
        for (int i = 0; i < size; ++i) {
            buffer.removeFirst();
            buffer.addLast(Math.random() - 0.5);
        }
    }

    /** Advances the simulation one time step by performing one iteration of
     *  the Karplus-Strong algorithm. */
    public void tic() {
        Double d1 = buffer.removeFirst();
        Double d2 = buffer.getFirst();
        Double avg = (d1 + d2) / 2;
        Double result = avg * DECAY;
        buffer.addLast(result);
    }

    /** Returns the sample at the front of the buffer. */
    public double sample() {
        return buffer.getFirst();
    }
}
