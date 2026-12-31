import browser.NgordnetQuery;
import browser.NgordnetQueryHandler;
import main.AutograderBuddy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Shared handlers, oracles, and query checks for the 4C / 4D local graders.
 * k==0 stays alphabetical unless a case collision makes order irrelevant.
 * k!=0 is ordered by occurrence count in the requested years, typically descending.
 */
final class GradeSupport {
    private static final Object HANDLER_LOCK = new Object();
    private static final Map<String, NgordnetQueryHandler> HANDLERS = new LinkedHashMap<>();
    private static Path dataDir;
    static int queries;

    private GradeSupport() {
    }

    static void resetQueries() {
        queries = 0;
    }

    static void exhaustSingles(NgordnetQueryHandler handler, WordNetOracle oracle) {
        for (String word : oracle.words()) {
            checkK0(handler, oracle, List.of(word), 0, 0, 0);
        }
    }

    static void exhaustPairs(NgordnetQueryHandler handler, WordNetOracle oracle) {
        List<String> words = oracle.words();
        for (int i = 0; i < words.size(); i++) {
            for (int j = i + 1; j < words.size(); j++) {
                checkK0(handler, oracle, List.of(words.get(i), words.get(j)), 0, 0, 0);
            }
        }
    }

    static void expectExact(NgordnetQueryHandler handler, List<String> words,
                            int start, int end, int k, String expected, String label) {
        String actual = ask(handler, words, start, end, k);
        List<String> expectedWords = parseList(expected, label);
        List<String> actualWords = parseList(actual, label);
        if (k == 0) {
            if (expected.equals(actual)) {
                return;
            }
            WordNetOracle oracle = oracleFor(handler);
            assertK0Matches(words, expectedWords, actualWords, oracle, label);
            return;
        }
        WordNetOracle oracle = oracleForCounts(handler);
        assertCountDescending(actualWords, oracle, start, end, label, words, k, actual);
        if (oracle.matchesHyponymSet(expectedWords, actualWords)) {
            return;
        }
        fail(label + " 期望同一组 top-k 词（按出现次数排序即可，不必按字母序） " + expected
                + "，实际 " + preview(actual)
                + "。查询 words=" + words + " start=" + start + " end=" + end + " k=" + k
                + "。例如 [cake, cookie, kiss, snap, wafer] 与按次数排的 [cake, kiss, snap, wafer, cookie] 都算对。");
    }

    static void checkK0(NgordnetQueryHandler handler, WordNetOracle oracle,
                        List<String> words, int start, int end, int k) {
        String actualRaw = ask(handler, words, start, end, k);
        List<String> actual = parseList(actualRaw, words.toString());
        List<String> expected = oracle.hyponyms(words);
        assertK0Matches(words, expected, actual, oracle, null);
    }

    private static void assertK0Matches(List<String> words, List<String> expected,
                                        List<String> actual, WordNetOracle oracle, String label) {
        String prefix = label == null ? "k==0 查询失败" : label + " 不匹配";
        boolean collision = oracle.collisionInvolved(expected, actual);
        if (!collision) {
            List<String> sorted = sortedCopy(actual);
            if (!actual.equals(sorted)) {
                fail(prefix + "：结果要按 Java 大小写敏感字典序。words=" + words + " 实际 " + oracle.format(actual));
            }
        }
        if (actual.size() != new TreeSet<>(actual).size()) {
            fail(prefix + "：结果里有重复词。words=" + words + " 实际 " + oracle.format(actual));
        }
        // 只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，
        // 查询词是否出现要看它是不是所有查询词的 hyponym。
        if (words != null && words.size() == 1) {
            String query = words.get(0);
            if (oracle.contains(query) && !oracle.singleWordResultIncludesQuery(query, actual)) {
                fail(prefix + "：只有一个单词的查询要包含自身。查询 "
                        + query + " 实际 " + oracle.format(actual));
            }
        }
        if (!oracle.matchesHyponymList(expected, actual)) {
            fail(prefix + "。words=" + words
                    + "\n期望 " + preview(oracle.format(expected))
                    + "\n实际 " + preview(oracle.format(actual))
                    + "。若词在 WordNet 里有大小写不同的写法，任一拼写都算对。");
        }
    }

    static void checkK(NgordnetQueryHandler handler, WordNetOracle oracle,
                       List<String> words, int start, int end, int k) {
        String actualRaw = ask(handler, words, start, end, k);
        List<String> actual = parseList(actualRaw, words.toString());
        List<String> hyponyms = oracle.hyponyms(words);
        Set<String> allowed = oracle.expandedHyponyms(new TreeSet<>(hyponyms));
        assertCountDescending(actual, oracle, start, end, null, words, k, actualRaw);
        if (actual.size() != new TreeSet<>(actual).size()) {
            fail("k!=0 的结果有重复词。实际 " + actualRaw);
        }
        List<String> nonzero = new ArrayList<>();
        for (String word : hyponyms) {
            if (oracle.totalCount(word, start, end) > 0) {
                nonzero.add(word);
            }
        }
        int expectSize = Math.min(k, nonzero.size());
        if (actual.size() != expectSize) {
            fail("k!=0 返回数量不对。words=" + words + " start=" + start + " end=" + end + " k=" + k
                    + " 期望 " + expectSize + " 个，实际 " + actual.size() + "。实际 " + preview(actualRaw)
                    + "。count 为 0 的词不能出现；不够 k 个时有多少返回多少。");
        }
        long minChosen = Long.MAX_VALUE;
        for (String word : actual) {
            if (!allowed.contains(word)) {
                fail("返回了不是 hyponym 的词 " + word + "。查询 " + words + " 实际 " + actualRaw);
            }
            long count = oracle.countForSpelling(word, start, end);
            if (count <= 0) {
                fail("k>0 时不能返回 count 为 0 的词 " + word + "。查询 " + words
                        + " 年份 " + start + "-" + end + " 实际 " + actualRaw);
            }
            minChosen = Math.min(minChosen, count);
        }
        for (String word : nonzero) {
            if (actualContainsSameWord(actual, oracle, word)) {
                continue;
            }
            long count = oracle.totalCount(word, start, end);
            if (count > minChosen) {
                fail("漏掉了 count 更大的词 " + word + " (" + count + ")，却返回了 count 更小的词。"
                        + " 查询 words=" + words + " start=" + start + " end=" + end + " k=" + k
                        + " 实际 " + preview(actualRaw)
                        + "。请确认用的是 count，不是 weight，并且加总没有溢出。");
            }
        }
        if (!oracle.hasBoundaryTie(words, start, end, k)) {
            List<String> expected = oracle.hyponyms(words, start, end, k);
            if (!oracle.matchesHyponymSet(expected, actual)) {
                fail("k!=0 查询失败。words=" + words + " start=" + start + " end=" + end + " k=" + k
                        + "\n期望 " + preview(oracle.format(expected))
                        + "\n实际 " + preview(actualRaw)
                        + "。结果按出现次数排序即可，不必按字母序。大小写碰撞时，任一合法拼写都算对。");
            }
        }
    }

    static String ask(NgordnetQueryHandler handler, List<String> words, int start, int end, int k) {
        queries++;
        NgordnetQuery query = new NgordnetQuery(new ArrayList<>(words), start, end, k);
        String actual;
        try {
            actual = handler.handle(query);
        } catch (RuntimeException e) {
            fail("handler.handle 抛了 " + describe(e) + "。查询 words=" + words
                    + " start=" + start + " end=" + end + " k=" + k);
            return "";
        }
        if (actual == null) {
            fail("handler.handle 返回了 null。查询 words=" + words);
        }
        return actual;
    }

    static List<String> parseList(String raw, String label) {
        if (raw.equals("[]")) {
            return new ArrayList<>();
        }
        if (raw.length() < 2 || raw.charAt(0) != '[' || raw.charAt(raw.length() - 1) != ']') {
            fail(label + " 的输出不是 List.toString() 格式: " + preview(raw));
        }
        String inner = raw.substring(1, raw.length() - 1);
        if (inner.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(inner.split(", ", -1)));
    }

    static NgordnetQueryHandler h11() {
        return handler("word_history_size3.csv", "synsets_size11.txt", "hyponyms_size11.txt");
    }

    static NgordnetQueryHandler h14() {
        return handler("word_history_size3.csv", "synsets_size14.txt", "hyponyms_size14.txt");
    }

    static NgordnetQueryHandler h16() {
        return handler("word_history_size3.csv", "synsets_size16.txt", "hyponyms_size16.txt");
    }

    static NgordnetQueryHandler h16AltHistory() {
        return handler("word_history_size4.csv", "synsets_size16.txt", "hyponyms_size16.txt");
    }

    static NgordnetQueryHandler h16WrongHist() {
        return handler("word_history_size3.csv", "synsets_size16.txt", "hyponyms_size16.txt");
    }

    static NgordnetQueryHandler h10() {
        return handler("word_history_size10.csv", "synsets_size10.txt", "hyponyms_size10.txt");
    }

    static NgordnetQueryHandler h10Hist() {
        return h10();
    }

    static NgordnetQueryHandler h25() {
        return handler("word_history_size25.csv", "synsets_size25.txt", "hyponyms_size25.txt");
    }

    static NgordnetQueryHandler h25Hist() {
        return h25();
    }

    static NgordnetQueryHandler hEecs() {
        return handler("word_history_eecs.csv", "synsets_eecs.txt", "hyponyms_eecs.txt");
    }

    static NgordnetQueryHandler hEecsHist() {
        return hEecs();
    }

    static NgordnetQueryHandler h1000() {
        return handler("word_history_size1291.csv", "synsets_size1000.txt", "hyponyms_size1000.txt");
    }

    static NgordnetQueryHandler h1000Hist() {
        return h1000();
    }

    static NgordnetQueryHandler hFull() {
        return handler("word_history_size14377.csv", "synsets_size82191.txt", "hyponyms_size82191.txt");
    }

    static NgordnetQueryHandler hFullHist() {
        return hFull();
    }

    static WordNetOracle oracle11() {
        return oracle("synsets_size11.txt", "hyponyms_size11.txt", null);
    }

    static WordNetOracle oracle14() {
        return oracle("synsets_size14.txt", "hyponyms_size14.txt", null);
    }

    static WordNetOracle oracle16() {
        return oracle("synsets_size16.txt", "hyponyms_size16.txt", null);
    }

    static WordNetOracle oracle10() {
        return oracle("synsets_size10.txt", "hyponyms_size10.txt", null);
    }

    static WordNetOracle oracle10Hist() {
        return oracle("synsets_size10.txt", "hyponyms_size10.txt", "word_history_size10.csv");
    }

    static WordNetOracle oracle25() {
        return oracle("synsets_size25.txt", "hyponyms_size25.txt", null);
    }

    static WordNetOracle oracle25Hist() {
        return oracle("synsets_size25.txt", "hyponyms_size25.txt", "word_history_size25.csv");
    }

    static WordNetOracle oracleEecs() {
        return oracle("synsets_eecs.txt", "hyponyms_eecs.txt", null);
    }

    static WordNetOracle oracleEecsHist() {
        return oracle("synsets_eecs.txt", "hyponyms_eecs.txt", "word_history_eecs.csv");
    }

    static WordNetOracle oracle1000() {
        return oracle("synsets_size1000.txt", "hyponyms_size1000.txt", null);
    }

    static WordNetOracle oracle1000Hist() {
        return oracle("synsets_size1000.txt", "hyponyms_size1000.txt", "word_history_size1291.csv");
    }

    static WordNetOracle oracleFull() {
        return oracle("synsets_size82191.txt", "hyponyms_size82191.txt", null);
    }

    static WordNetOracle oracleFullHist() {
        return oracle("synsets_size82191.txt", "hyponyms_size82191.txt", "word_history_size14377.csv");
    }

    static WordNetOracle oracle16WrongHist() {
        return oracle("synsets_size16.txt", "hyponyms_size16.txt", "word_history_size3.csv");
    }

    static WordNetOracle oracle(String synset, String hyponym, String history) {
        Path dir = dataDir();
        Path historyPath = history == null ? null : dir.resolve(history);
        return WordNetOracle.load(dir.resolve(synset), dir.resolve(hyponym), historyPath);
    }

    static NgordnetQueryHandler handler(String wordHistory, String synset, String hyponym) {
        synchronized (HANDLER_LOCK) {
            String key = wordHistory + "|" + synset + "|" + hyponym;
            NgordnetQueryHandler cached = HANDLERS.get(key);
            if (cached != null) {
                return cached;
            }
            Path dir = dataDir();
            NgordnetQueryHandler created;
            try {
                created = AutograderBuddy.getHyponymsHandler(
                        dir.resolve(wordHistory).toString(),
                        dir.resolve("year_history.csv").toString(),
                        dir.resolve(synset).toString(),
                        dir.resolve(hyponym).toString());
            } catch (RuntimeException e) {
                fail("AutograderBuddy.getHyponymsHandler 失败: " + describe(e)
                        + "。先把这个方法填上，返回能处理 hyponym 查询的 handler。");
                return null;
            }
            if (created == null) {
                fail("getHyponymsHandler 返回了 null。");
            }
            HANDLERS.put(key, created);
            return created;
        }
    }

    static Path dataDir() {
        if (dataDir != null) {
            return dataDir;
        }
        Path[] candidates = {
                Path.of("data"),
                Path.of("src/data"),
                Path.of("proj4cd/data"),
                Path.of("proj4cd/src/data")
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate.resolve("synsets_size16.txt"))
                    && Files.isRegularFile(candidate.resolve("year_history.csv"))) {
                dataDir = candidate;
                return dataDir;
            }
        }
        fail("找不到 WordNet 数据。请在 proj4cd 模块目录运行，并确认 data 里有 synsets_size16.txt。");
        return Path.of("data");
    }

    static String describe(Throwable thrown) {
        String message = thrown.getMessage();
        if (message == null || message.isBlank()) {
            return thrown.getClass().getSimpleName();
        }
        return thrown.getClass().getSimpleName() + ": " + message;
    }

    static String preview(String text) {
        if (text == null) {
            return "null";
        }
        return text.length() <= 240 ? text : text.substring(0, 240) + "...(" + text.length() + " chars)";
    }

    static void fail(String message) {
        throw new AssertionError(message);
    }

    /** k!=0: counts must be non-increasing. Equal counts may appear in either order. */
    private static void assertCountDescending(List<String> actual, WordNetOracle oracle,
                                              int start, int end, String label,
                                              List<String> words, int k, String actualRaw) {
        for (int i = 1; i < actual.size(); i++) {
            long prev = oracle.countForSpelling(actual.get(i - 1), start, end);
            long cur = oracle.countForSpelling(actual.get(i), start, end);
            if (prev < cur) {
                String prefix = label == null ? "k!=0 查询失败" : label + " 不匹配";
                fail(prefix + "：k!=0 的结果要按出现次数从高到低排列，不必按字母序。"
                        + "次数相同的词谁先谁后都可以。words=" + words
                        + " start=" + start + " end=" + end + " k=" + k
                        + "。 " + actual.get(i - 1) + " (" + prev + ") 排在 "
                        + actual.get(i) + " (" + cur + ") 前面。实际 " + preview(actualRaw));
            }
        }
    }

    private static boolean actualContainsSameWord(List<String> actual, WordNetOracle oracle, String word) {
        for (String picked : actual) {
            if (oracle.sameWord(picked, word)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> sortedCopy(List<String> words) {
        List<String> copy = new ArrayList<>(words);
        Collections.sort(copy);
        return copy;
    }

    /** Used only by expectExact fallback when hard-coded strings do not match exactly. */
    private static WordNetOracle oracleFor(NgordnetQueryHandler handler) {
        if (handler == hFull() || handler == hFullHist()) {
            return oracleFull();
        }
        if (handler == hEecs() || handler == hEecsHist()) {
            return oracleEecs();
        }
        if (handler == h16() || handler == h16AltHistory() || handler == h16WrongHist()) {
            return oracle16();
        }
        if (handler == h11()) {
            return oracle11();
        }
        if (handler == h14()) {
            return oracle14();
        }
        if (handler == h10() || handler == h10Hist()) {
            return oracle10();
        }
        if (handler == h25() || handler == h25Hist()) {
            return oracle25();
        }
        if (handler == h1000() || handler == h1000Hist()) {
            return oracle1000();
        }
        return oracle16();
    }

    /** History-backed oracle so k!=0 expectExact can check occurrence counts. */
    private static WordNetOracle oracleForCounts(NgordnetQueryHandler handler) {
        if (handler == hFullHist()) {
            return oracleFullHist();
        }
        if (handler == hEecsHist()) {
            return oracleEecsHist();
        }
        if (handler == h16WrongHist()) {
            return oracle16WrongHist();
        }
        if (handler == h10Hist()) {
            return oracle10Hist();
        }
        if (handler == h25Hist()) {
            return oracle25Hist();
        }
        if (handler == h1000Hist()) {
            return oracle1000Hist();
        }
        if (handler == h16AltHistory()) {
            return oracle("synsets_size16.txt", "hyponyms_size16.txt", "word_history_size4.csv");
        }
        if (handler == h16() || handler == hFull() || handler == hEecs()
                || handler == h10() || handler == h25() || handler == h1000()) {
            return oracleFor(handler);
        }
        return oracleFor(handler);
    }
}
