public class StarTriangle5 {
    /**
     * Prints a right-aligned triangle of stars ('*') with 5 lines.
     * The first row contains 1 star, the second 2 stars, and so on.
     */
    public static void starTriangle5() {
        for (int i = 1; i <= 5; ++i) {
            String s = "";
            for (int k = 1; k <= 5 - i; k++) {
                s += " ";
            }
            IO.println(s + "*".repeat(i));
        }
    }

    void main() {
        starTriangle5();
    }
}
