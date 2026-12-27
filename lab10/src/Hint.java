public class Hint {
    void main() {
        IO.println("The powers of 256 in Java are:");
        int x = 1;
        for (int i = 0; i < 10; i += 1) {
            IO.println(i + "th power: " + x);
            x = x * 256;
        }

        int y = 1;
        for (int i = 0; i < 32; ++i) {
            y *= 2;
        }
        IO.println("y is:" + y);
        IO.println("255 * 256^3: " + Math.powExact(256, 3) * 255);
    }
}
