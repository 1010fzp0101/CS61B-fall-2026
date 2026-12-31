package main;

import edu.princeton.cs.algs4.In;
import org.antlr.v4.runtime.tree.Tree;
import org.jspecify.annotations.NonNull;

import java.sql.Time;
import java.util.*;

public class WordNet {
    private AdjacencyListDG idDG;
    private Map<String, List<Integer>> wordToIDs;
    private Map<Integer, List<String>> idToWord;
    private NGramMap ngm;

    public WordNet(String HYPONYM_FILE, String SYNSETS_FILE) {
        idDG = new AdjacencyListDG();
        wordToIDs = new HashMap<>();
        idToWord = new HashMap<>();

        In hFile = new In(HYPONYM_FILE);
        In sFile = new In(SYNSETS_FILE);

        while (!sFile.isEmpty()) {
            String nextLine = sFile.readLine();
            String[] splitLine = nextLine.split(",");
            String[] words = splitLine[1].split(" ");
            idToWord.put(Integer.parseInt(splitLine[0]), Arrays.asList(words));
            for (String word : words) {
                if (wordToIDs.containsKey(word)) {
                    wordToIDs.get(word).add(Integer.parseInt(splitLine[0]));
                } else {
                    List<Integer> lis = new ArrayList<>();
                    lis.add(Integer.parseInt(splitLine[0]));
                    wordToIDs.put(word, lis);
                }
            }
        }
        while (!hFile.isEmpty()) {
            String nextLine = hFile.readLine();
            String[] splitLine = nextLine.split(",");
            int id = Integer.parseInt(splitLine[0]);
            List<Integer> lis = new ArrayList<>();
            for (int i = 1; i < splitLine.length; ++i) {
                lis.add(Integer.parseInt(splitLine[i]));
            }
            idDG.add(id, lis);
        }

    }

    public WordNet(String HYPONYM_FILE, String SYNSETS_FILE, String wordHistoryFile, String yearHistoryFile) {
        idDG = new AdjacencyListDG();
        wordToIDs = new HashMap<>();
        idToWord = new HashMap<>();
        ngm = new NGramMap(wordHistoryFile, yearHistoryFile);

        In hFile = new In(HYPONYM_FILE);
        In sFile = new In(SYNSETS_FILE);

        while (!sFile.isEmpty()) {
            String nextLine = sFile.readLine();
            String[] splitLine = nextLine.split(",");
            String[] words = splitLine[1].split(" ");
            idToWord.put(Integer.parseInt(splitLine[0]), Arrays.asList(words));
            for (String word : words) {
                if (wordToIDs.containsKey(word)) {
                    wordToIDs.get(word).add(Integer.parseInt(splitLine[0]));
                } else {
                    List<Integer> lis = new ArrayList<>();
                    lis.add(Integer.parseInt(splitLine[0]));
                    wordToIDs.put(word, lis);
                }
            }
        }
        while (!hFile.isEmpty()) {
            String nextLine = hFile.readLine();
            String[] splitLine = nextLine.split(",");
            int id = Integer.parseInt(splitLine[0]);
            List<Integer> lis = new ArrayList<>();
            for (int i = 1; i < splitLine.length; ++i) {
                lis.add(Integer.parseInt(splitLine[i]));
            }
            idDG.add(id, lis);
        }
    }

    public List<String> getHyponyms(List<String> words, int startYear, int endYear, int k) {
        Set<String> set = getHyponyms(words);
        Map<String, Double> map = new TreeMap<>();
        for (String word : set) {
            TimeSeries ts = new TimeSeries();
            ts = ngm.countHistory(word, startYear, endYear);
            double count = 0.0;
            for (double d : ts.values()) {
                count += d;
            }
            if (count == 0) {
                continue;
            }
            map.put(word, count);
        }
        if (map.isEmpty()) {
            return new ArrayList<>();
        }
        int size = Math.min(map.size(), k);
        int i = 1;
        List<String> list = new ArrayList<>(map.keySet());
        list.sort((e1, e2) -> {
            int cmp = (-1) * Double.compare(map.get(e1), map.get(e2));
            return cmp != 0 ? cmp : e1.compareTo(e2);
        });
        return list.subList(0, size);
    }

    public Set<String> getHyponyms(List<String> words) {
        List<Set<String>> wordSet = new ArrayList<>();
        for (String word: words) {
            Set<String> set = getHyponyms(word);
            wordSet.add(set);
        }
        return interaction(wordSet);
    }

    private Set<String> interaction(List<Set<String>> sets) {
            if (sets == null || sets.isEmpty()) {
                return new TreeSet<>();
            }

            for (Set<String> s : sets) {
                if (s == null || s.isEmpty()) {
                    return new TreeSet<>();
                }
            }

            Set<String> smallest = Collections.min(sets, Comparator.comparingInt(Set::size));
            Set<String> result = new TreeSet<>(smallest);

            for (Set<String> s : sets) {
                if (s != smallest) {
                    result.retainAll(s);
                    if (result.isEmpty()) {
                        break; // 提前剪枝
                    }
                }
            }
            return result;
        }

    private Set<String> getHyponyms(String word) {
        Set<String> result = new TreeSet<>();
        List<Integer> ids = wordToIDs.get(word);
        getHelper(ids, result);
        return result;
    }

    private void getHelper(List<Integer> hyponyms, Set<String> result) {
        if (hyponyms == null || hyponyms.isEmpty()) {
            return;
        }
        for (int hyponym : hyponyms) {
            List<Integer> hh = idDG.getHyponyms(hyponym);
            getHelper(hh, result);
            result.addAll(idToWord.get(hyponym));
        }
    }

    /* the functions below are just for test*/

    public AdjacencyListDG getDG() {
        return idDG;
    }

    public Map<String, List<Integer>> getWordToIDs() {
        return wordToIDs;
    }

    public Map<Integer, List<String>> getIdToWord() {
        return idToWord;
    }

}
