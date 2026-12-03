import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;

public class ArrayExercisesTest {
    @Test
    @DisplayName("filterPositive: keeps positives, in order")
    public void testBasic() {
        List<Integer> L = new ArrayList<>(List.of(0, -2, 3, 4, -5, 1));
        assertThat(ArrayExercises.filterPositive(L)).asList().containsExactly(3, 4, 1).inOrder();
        assertThat(L).containsExactly(0, -2, 3, 4, -5, 1).inOrder();
    }

    @Test
    @DisplayName("filterPositive: no positives gives an empty array")
    public void testNone() {
        assertThat(ArrayExercises.filterPositive(List.of(-1, 0, -8))).asList().isEmpty();
        assertThat(ArrayExercises.filterPositive(List.of())).asList().isEmpty();
    }

    @Test
    @DisplayName("filterPositive: all positives are copied")
    public void testAll() {
        assertThat(ArrayExercises.filterPositive(List.of(2, 2, 9))).asList().containsExactly(2, 2, 9).inOrder();
    }
}
