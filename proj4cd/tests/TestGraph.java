import main.AdjacencyListDG;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;

public class TestGraph {
    @Test
    public void testContains() {
        AdjacencyListDG dg = new AdjacencyListDG();
        dg.add(1, null);
        dg.add(2, null);
        dg.add(5, null);
        assertThat(dg.contains(3)).isFalse();
        assertThat(dg.contains(1)).isTrue();
        assertThat(dg.contains(2)).isTrue();
        assertThat(dg.contains(5)).isTrue();
    }

    @Test
    public void testAdd() {
        AdjacencyListDG dg = new AdjacencyListDG();
        dg.add(2);
        assertThat(dg.contains(2)).isTrue();
        assertThat(dg.getHyponyms(2)).isEmpty();
        List<Integer> neighbors = List.of(2, 3, 5);
        dg.add(1, neighbors);
        assertThat(dg.getHyponyms(1)).containsExactly(2, 3, 5);
        neighbors = List.of(10);
        dg.add(1, neighbors);
        assertThat(dg.getHyponyms(1)).containsExactly(2, 3, 5, 10);
    }

}
