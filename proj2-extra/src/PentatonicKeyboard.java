import edu.princeton.cs.algs4.StdAudio;
import edu.princeton.cs.algs4.StdDraw;

/** A five-key pentatonic keyboard played with the computer keyboard.
 *  No graphics required — the StdDraw window just needs to exist (and have
 *  focus!) so it can receive your key presses. */
public class PentatonicKeyboard {
    // The C major pentatonic scale: C4, D4, E4, G4, A4.
    // Suggested keys: a s d f g.
    static String keyboard = "asdfg";
    static GuitarString[] gsArr = {
            new GuitarString(261.63),
            new GuitarString(293.66),
            new GuitarString(329.63),
            new GuitarString(392.00),
            new GuitarString(440.00),
    };

    static void main() {
        // StdDraw needs a window to capture keystrokes. This is enough:
        StdDraw.setCanvasSize(400, 100);
        StdDraw.text(0.5, 0.5, "click here, then play: a s d f g");

        while (true) {
            if (StdDraw.hasNextKeyTyped()) {
                char c = StdDraw.nextKeyTyped();
                int index = keyboard.indexOf(c);
                if (index != -1) {
                    gsArr[index].pluck();
                }
            }

            double sum = 0.0;
            for (int i = 0; i < 5; ++i){
                sum += gsArr[i].sample();
                gsArr[i].tic();
            }
            StdAudio.play(sum);
        }
    }
}
