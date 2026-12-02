import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.jupiter.api.Assertions.assertAll;

/**
 * Grades the four HW2 methods by behavior. These are scoring tests, not examples
 * for students to copy into main.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class HW02GraderTest {

    /** Right-aligned triangle: row i (1-based) is (n - i) spaces followed by i stars. */
    private static List<String> triangleLines(int n) {
        List<String> lines = new ArrayList<>();
        for (int stars = 1; stars <= n; stars++) {
            lines.add(" ".repeat(n - stars) + "*".repeat(stars));
        }
        return lines;
    }

    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream captured = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        System.setOut(captured);
        try {
            action.run();
            captured.flush();
            return buffer.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(original);
        }
    }

    /** println and print are both accepted; a second trailing newline is not. */
    private static String stripOneTrailingNewline(String output) {
        if (output.endsWith("\r\n")) {
            return output.substring(0, output.length() - 2);
        }
        if (output.endsWith("\n") || output.endsWith("\r")) {
            return output.substring(0, output.length() - 1);
        }
        return output;
    }

    private static void assertTriangle(int n) {
        List<String> actual = capture(() -> StarTriangleN.starTriangle(n)).lines().toList();
        assertWithMessage("starTriangle(%s)", n)
                .that(actual)
                .containsExactlyElementsIn(triangleLines(n))
                .inOrder();
    }

    private static void assertIndexed(String input, String expected) {
        String actual = stripOneTrailingNewline(capture(() -> PrintIndexed.printIndexed(input)));
        assertWithMessage("printIndexed(\"%s\")", input).that(actual).isEqualTo(expected);
    }

    private static void assertDoubled(String input, String expected) {
        assertWithMessage("doubleUp(\"%s\")", input)
                .that(DoubleUp.doubleUp(input))
                .isEqualTo(expected);
    }

    @Test
    @Order(1)
    @DisplayName("StarTriangle5 exact triangle (25 pts)")
    public void starTriangle5() {
        assertAll(() -> assertWithMessage("starTriangle5()")
                .that(capture(StarTriangle5::starTriangle5).lines().toList())
                .containsExactlyElementsIn(triangleLines(5))
                .inOrder());
    }

    @Test
    @Order(2)
    @DisplayName("StarTriangleN for N = 0, 1, 6, and 10 (25 pts)")
    public void starTriangleN() {
        assertAll(
                () -> assertWithMessage("starTriangle(0) should print nothing")
                        .that(capture(() -> StarTriangleN.starTriangle(0)))
                        .isEmpty(),
                () -> assertTriangle(1),
                () -> assertTriangle(6),
                () -> assertTriangle(10));
    }

    @Test
    @Order(3)
    @DisplayName("PrintIndexed spec examples and edge cases (25 pts)")
    public void printIndexed() {
        assertAll(
                () -> assertIndexed("hello", "h4e3l2l1o0"),
                () -> assertIndexed("cat", "c2a1t0"),
                () -> assertIndexed("", ""),
                () -> assertIndexed("a", "a0"),
                () -> assertIndexed("abcdefghijkl", "a11b10c9d8e7f6g5h4i3j2k1l0"),
                () -> assertIndexed("a b", "a2 1b0"));
    }

    @Test
    @Order(4)
    @DisplayName("DoubleUp return value (25 pts)")
    public void doubleUp() {
        assertAll(
                () -> assertDoubled("hello", "hheelllloo"),
                () -> assertDoubled("cat", "ccaatt"),
                () -> assertDoubled("", ""),
                () -> assertDoubled("a", "aa"),
                () -> assertDoubled("a b", "aa  bb"),
                () -> assertDoubled("abcdefghijkl", "aabbccddeeffgghhiijjkkll"));
    }
}
