import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;

/**
 * Compares trace/particle-prediction.txt with what Particle.main prints.
 * Write your four lines before you run this test.
 */
public class ParticleTraceTest {
    @Test
    @DisplayName("particle prediction matches the four printed lines")
    public void testPrediction() throws Exception {
        Path path = Path.of("trace", "particle-prediction.txt");
        if (!Files.exists(path)) {
            path = Path.of("disc", "trace", "particle-prediction.txt");
        }
        assertThat(Files.exists(path)).isTrue();

        List<String> predicted = new ArrayList<>();
        for (String line : Files.readAllLines(path)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            predicted.add(trimmed);
        }
        assertThat(predicted).doesNotContain("TODO");
        assertThat(predicted).hasSize(4);

        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        System.setOut(new PrintStream(captured));
        try {
            Particle.main(new String[0]);
        } finally {
            System.setOut(previous);
        }
        List<String> actual = new ArrayList<>();
        for (String line : captured.toString().split("\\R")) {
            if (!line.isBlank()) {
                actual.add(line.trim());
            }
        }
        assertThat(predicted).containsExactlyElementsIn(actual).inOrder();
    }
}
