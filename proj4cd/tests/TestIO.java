import main.AdjacencyListDG;
import main.WordNet;
import main.Main;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.google.common.truth.Truth.assertThat;
import static main.Main.*;


public class TestIO {
    @Test
    public void testSize10() {
        WordNet wd = new WordNet(HYPONYMS_SIZE16_FILE, SYNSETS_SIZE16_FILE);
        AdjacencyListDG idDG = wd.getDG();
        Map<String, List<Integer>> wordToIDs = wd.getWordToIDs();
        Map<Integer, List<String>> idToWord = wd.getIdToWord();
        IO.println(wordToIDs.toString());
        IO.println(idToWord.toString());
        assertThat(wordToIDs.get("event")).containsExactly(0);
        assertThat(wordToIDs.get("happening")).containsExactly(1);
        assertThat(wordToIDs.get("occurrence")).containsExactly(1);
        assertThat(wordToIDs.get("natural_event")).containsExactly(1);
        assertThat(wordToIDs.get("occurrent")).containsExactly(1);
        assertThat(wordToIDs.get("mutation")).containsExactly(13);
        assertThat(idToWord.get(0)).containsExactly("event");
        assertThat(idToWord.get(8)).containsExactly("change");
        assertThat(idToWord.get(15)).containsExactly("flashback");
        assertThat(idToWord.get(2)).containsExactly("change", "alteration", "modification");
        assertThat(idDG.contains(7)).isTrue();
        assertThat(idDG.contains(14)).isTrue();
        assertThat(idDG.contains(15)).isFalse();
        assertThat(idDG.getHyponyms(0)).containsExactly(1, 6, 14);
        assertThat(idDG.getHyponyms(11)).containsExactly(12, 13);
    }
}
