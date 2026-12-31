import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Independent WordNet / NGram oracle used only by the local grader.
 * Parses synset, hyponym, and word-history files from scratch.
 */
final class WordNetOracle {
    private static final Map<String, WordNetOracle> CACHE = new LinkedHashMap<>();

    private final Map<Integer, List<String>> synsetWords = new HashMap<>();
    private final Map<String, List<Integer>> wordToSynsets = new HashMap<>();
    private final Map<Integer, List<Integer>> hyponyms = new HashMap<>();
    private final Map<String, Map<Integer, Long>> counts = new HashMap<>();
    private final Set<String> allWords = new TreeSet<>();
    private final Map<String, Set<String>> spellingsByLower = new HashMap<>();

    private WordNetOracle() {
    }

    static synchronized WordNetOracle load(Path synsetFile, Path hyponymFile, Path wordHistoryFile) {
        String key = synsetFile.toAbsolutePath() + "|" + hyponymFile.toAbsolutePath() + "|"
                + (wordHistoryFile == null ? "" : wordHistoryFile.toAbsolutePath());
        WordNetOracle cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        WordNetOracle oracle = new WordNetOracle();
        oracle.readSynsets(synsetFile);
        oracle.readHyponyms(hyponymFile);
        if (wordHistoryFile != null) {
            oracle.readCounts(wordHistoryFile);
        }
        CACHE.put(key, oracle);
        return oracle;
    }

    List<String> words() {
        return new ArrayList<>(allWords);
    }

    boolean contains(String word) {
        return wordToSynsets.containsKey(word);
    }

    static String caseKey(String word) {
        return word.toLowerCase(Locale.ROOT);
    }

    boolean knowsWord(String word) {
        if (word == null || word.isEmpty()) {
            return false;
        }
        return spellingsByLower.containsKey(caseKey(word));
    }

    boolean sameWord(String a, String b) {
        return caseKey(a).equals(caseKey(b));
    }

    Set<String> spellings(String word) {
        Set<String> spellings = spellingsByLower.get(caseKey(word));
        if (spellings == null) {
            return Set.of();
        }
        return Collections.unmodifiableSet(spellings);
    }

    String resolveInGraph(String word) {
        if (contains(word)) {
            return word;
        }
        for (String spelling : spellings(word)) {
            if (contains(spelling)) {
                return spelling;
            }
        }
        return word;
    }

    Set<String> expandedHyponyms(Set<String> hyponyms) {
        Set<String> expanded = new HashSet<>();
        for (String word : hyponyms) {
            expanded.add(word);
            expanded.addAll(spellings(word));
        }
        return expanded;
    }

    boolean collisionInvolved(List<String> expected, List<String> actual) {
        if (hasCaseCollision(expected) || hasCaseCollision(actual)) {
            return true;
        }
        Set<String> expectedExact = new HashSet<>(expected);
        for (String word : actual) {
            if (expectedExact.contains(word)) {
                continue;
            }
            for (String candidate : expected) {
                if (sameWord(candidate, word)) {
                    return true;
                }
            }
        }
        return false;
    }

    boolean hasCaseCollision(List<String> words) {
        Set<String> seen = new HashSet<>();
        for (String word : words) {
            if (!seen.add(caseKey(word))) {
                return true;
            }
        }
        return false;
    }

    boolean matchesHyponymList(List<String> expected, List<String> actual) {
        if (actual.size() != new TreeSet<>(actual).size()) {
            return false;
        }
        if (expected.equals(actual)) {
            return true;
        }
        if (!collisionInvolved(expected, actual)) {
            return false;
        }
        Set<String> expectedKeys = new HashSet<>();
        Set<String> actualKeys = new HashSet<>();
        for (String word : expected) {
            expectedKeys.add(caseKey(word));
        }
        for (String word : actual) {
            actualKeys.add(caseKey(word));
        }
        if (!expectedKeys.equals(actualKeys)) {
            return false;
        }
        Set<String> allowed = expandedHyponyms(new TreeSet<>(expected));
        for (String word : actual) {
            if (!allowed.contains(word) && spellings(word).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    boolean matchesHyponymSet(List<String> expected, List<String> actual) {
        if (actual.size() != new TreeSet<>(actual).size()) {
            return false;
        }
        Set<String> expectedKeys = new HashSet<>();
        Set<String> actualKeys = new HashSet<>();
        for (String word : expected) {
            expectedKeys.add(caseKey(word));
        }
        for (String word : actual) {
            actualKeys.add(caseKey(word));
        }
        if (!expectedKeys.equals(actualKeys)) {
            return false;
        }
        Set<String> allowed = expandedHyponyms(new TreeSet<>(expected));
        for (String word : actual) {
            if (!allowed.contains(word) && spellings(word).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    boolean singleWordResultIncludesQuery(String query, List<String> actual) {
        if (!contains(query)) {
            return true;
        }
        for (String word : actual) {
            if (sameWord(word, query)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 大小写敏感的 hyponym 交集。只有一个单词的查询要包含自身，
     * 因为 hyponymsOf 会遍历该词自己的 synset。
     * 多个单词的查询按 hyponym 交集，查询词是否出现要看它是不是所有查询词的 hyponym。
     */
    List<String> hyponyms(List<String> words) {
        if (words == null || words.isEmpty()) {
            return List.of();
        }
        Set<String> intersection = null;
        for (String word : words) {
            Set<String> bag = hyponymsOf(word);
            if (intersection == null) {
                intersection = bag;
            } else {
                intersection.retainAll(bag);
            }
        }
        // 单词查询的兜底：遍历 synset 时本来就会带上自身。
        List<String> result = new ArrayList<>(intersection);
        Collections.sort(result);
        return result;
    }

    List<String> hyponyms(List<String> words, int startYear, int endYear, int k) {
        List<String> all = hyponyms(words);
        if (k == 0) {
            return all;
        }
        List<Scored> scored = new ArrayList<>();
        for (String word : all) {
            long count = totalCount(word, startYear, endYear);
            if (count > 0) {
                scored.add(new Scored(word, count));
            }
        }
        scored.sort((a, b) -> {
            int cmp = Long.compare(b.count, a.count);
            if (cmp != 0) {
                return cmp;
            }
            return a.word.compareTo(b.word);
        });
        int take = Math.min(k, scored.size());
        List<String> chosen = new ArrayList<>();
        for (int i = 0; i < take; i++) {
            chosen.add(scored.get(i).word);
        }
        return chosen;
    }

    boolean hasBoundaryTie(List<String> words, int startYear, int endYear, int k) {
        if (k <= 0) {
            return false;
        }
        List<Long> nonzero = new ArrayList<>();
        for (String word : hyponyms(words)) {
            long count = totalCount(word, startYear, endYear);
            if (count > 0) {
                nonzero.add(count);
            }
        }
        if (nonzero.size() <= k) {
            return false;
        }
        nonzero.sort(Collections.reverseOrder());
        return nonzero.get(k - 1).equals(nonzero.get(k));
    }

    long totalCount(String word, int startYear, int endYear) {
        return totalCountExact(word, startYear, endYear);
    }

    long countForSpelling(String word, int startYear, int endYear) {
        long best = totalCountExact(word, startYear, endYear);
        for (String spelling : spellings(word)) {
            best = Math.max(best, totalCountExact(spelling, startYear, endYear));
        }
        return best;
    }

    private long totalCountExact(String word, int startYear, int endYear) {
        Map<Integer, Long> history = counts.get(word);
        if (history == null) {
            return 0L;
        }
        long sum = 0L;
        for (Map.Entry<Integer, Long> entry : history.entrySet()) {
            int year = entry.getKey();
            if (year >= startYear && year <= endYear) {
                sum += entry.getValue();
            }
        }
        return sum;
    }

    String format(List<String> words) {
        return words.toString();
    }

    private Set<String> hyponymsOf(String word) {
        List<Integer> starts = wordToSynsets.get(word);
        Set<String> bag = new HashSet<>();
        if (starts == null) {
            return bag;
        }
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<Integer> stack = new ArrayDeque<>(starts);
        while (!stack.isEmpty()) {
            int node = stack.removeLast();
            if (!seen.add(node)) {
                continue;
            }
            List<String> synset = synsetWords.get(node);
            if (synset != null) {
                bag.addAll(synset);
            }
            List<Integer> next = hyponyms.get(node);
            if (next != null) {
                stack.addAll(next);
            }
        }
        return bag;
    }

    private void readSynsets(Path file) {
        for (String raw : readLines(file)) {
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split(",", 3);
            if (parts.length < 2) {
                throw new IllegalStateException("synset 行格式不对: " + line);
            }
            int id = Integer.parseInt(parts[0].trim());
            String[] words = parts[1].trim().split(" ");
            List<String> list = new ArrayList<>();
            for (String word : words) {
                if (word.isEmpty()) {
                    continue;
                }
                list.add(word);
                allWords.add(word);
                spellingsByLower.computeIfAbsent(caseKey(word), unused -> new TreeSet<>()).add(word);
                wordToSynsets.computeIfAbsent(word, unused -> new ArrayList<>()).add(id);
            }
            synsetWords.put(id, list);
            hyponyms.putIfAbsent(id, new ArrayList<>());
        }
    }

    private void readHyponyms(Path file) {
        for (String raw : readLines(file)) {
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split(",");
            int src = Integer.parseInt(parts[0].trim());
            List<Integer> edges = hyponyms.computeIfAbsent(src, unused -> new ArrayList<>());
            for (int i = 1; i < parts.length; i++) {
                String token = parts[i].trim();
                if (!token.isEmpty()) {
                    edges.add(Integer.parseInt(token));
                }
            }
        }
    }

    private void readCounts(Path file) {
        for (String raw : readLines(file)) {
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\t");
            if (parts.length < 3) {
                continue;
            }
            String word = parts[0];
            int year = Integer.parseInt(parts[1].trim());
            long count = (long) Double.parseDouble(parts[2].trim());
            counts.computeIfAbsent(word, unused -> new HashMap<>()).merge(year, count, Long::sum);
        }
    }

    private static List<String> readLines(Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("读不了 " + file + "：" + e.getMessage(), e);
        }
    }

    private record Scored(String word, long count) {
    }

    Collection<String> ngramWords() {
        return counts.keySet();
    }

}
