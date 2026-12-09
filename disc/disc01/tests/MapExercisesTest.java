import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.google.common.truth.Truth.assertThat;

public class MapExercisesTest {
    private static void assertLessThanMap(List<Integer> input, Map<Integer, List<Integer>> expected) {
        Map<Integer, List<Integer>> actual = MapExercises.buildLessThanMap(input);
        assertThat(actual.keySet()).containsExactlyElementsIn(expected.keySet());
        for (Integer key : expected.keySet()) {
            assertThat(actual.get(key)).containsExactlyElementsIn(expected.get(key));
        }
    }

    @Test
    @DisplayName("buildLessThanMap: worksheet example [4, 1, 3, 3]")
    public void testExample() {
        assertLessThanMap(List.of(4, 1, 3, 3), Map.of(
                1, List.of(),
                3, List.of(1),
                4, List.of(1, 3)
        ));
    }

    @Test
    @DisplayName("buildLessThanMap: duplicates and negatives, order ignored")
    public void testDuplicates() {
        assertLessThanMap(List.of(2, -1, 2, 0, -1), Map.of(
                -1, List.of(),
                0, List.of(-1),
                2, List.of(-1, 0)
        ));
    }

    @Test
    @DisplayName("buildLessThanMap: empty list")
    public void testEmpty() {
        assertThat(MapExercises.buildLessThanMap(List.of())).isEmpty();
    }

    @Test
    @DisplayName("buildLessThanMap: one element maps to an empty list")
    public void testSingleton() {
        assertLessThanMap(List.of(7), Map.of(7, List.of()));
    }

    @Test
    @DisplayName("buildLessThanMap: does not modify the input list")
    public void testDoesNotModifyInput() {
        List<Integer> L = new java.util.ArrayList<>(List.of(3, 1, 3));
        MapExercises.buildLessThanMap(L);
        assertThat(L).containsExactly(3, 1, 3).inOrder();
    }
}
