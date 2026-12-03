import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;

public class ListExercisesTest {
    /** Fails the test if the solution calls retainAll. */
    private static final class NoRetainList extends ArrayList<Integer> {
        NoRetainList(Collection<Integer> items) {
            super(items);
        }

        @Override
        public boolean retainAll(Collection<?> c) {
            throw new AssertionError("Do not use retainAll");
        }
    }

    @Test
    @DisplayName("common: items in both lists, in L1 order, no duplicates")
    public void testCommonBasic() {
        List<Integer> L1 = new NoRetainList(List.of(1, 2, 2, 3, 4));
        List<Integer> L2 = new NoRetainList(List.of(4, 2, 2, 9));
        assertThat(ListExercises.common(L1, L2)).containsExactly(2, 4).inOrder();
        assertThat(L1).containsExactly(1, 2, 2, 3, 4).inOrder();
        assertThat(L2).containsExactly(4, 2, 2, 9).inOrder();
    }

    @Test
    @DisplayName("common: no shared items, or an empty input")
    public void testCommonEmpty() {
        assertThat(ListExercises.common(List.of(1, 2), List.of(3))).isEmpty();
        assertThat(ListExercises.common(List.of(), List.of(1))).isEmpty();
        assertThat(ListExercises.common(List.of(1), List.of())).isEmpty();
    }

    @Test
    @DisplayName("common: returns a new list")
    public void testCommonNewList() {
        List<Integer> L1 = new ArrayList<>(List.of(1, 2));
        List<Integer> L2 = new ArrayList<>(List.of(2));
        List<Integer> result = ListExercises.common(L1, L2);
        assertThat(result).isNotSameInstanceAs(L1);
        assertThat(result).isNotSameInstanceAs(L2);
    }

    @Test
    @DisplayName("capitalize: uppercases every string in place")
    public void testCapitalize() {
        List<String> L = new ArrayList<>(List.of("cat", "Dog", "BIRD"));
        ListExercises.capitalize(L);
        assertThat(L).containsExactly("CAT", "DOG", "BIRD").inOrder();
    }

    @Test
    @DisplayName("capitalize: empty list stays empty")
    public void testCapitalizeEmpty() {
        List<String> L = new ArrayList<>();
        ListExercises.capitalize(L);
        assertThat(L).isEmpty();
    }
}
